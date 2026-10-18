package com.linkednest.network.passive.voice;

import com.linkednest.network.passive.voice.audio.AudioCapture;
import com.linkednest.network.passive.voice.audio.AudioMixer;
import com.linkednest.network.passive.voice.audio.VoiceCipher;
import com.linkednest.network.passive.voice.audio.VoiceEventListener;
import com.linkednest.network.passive.voice.video.ImageAssembly;

import javax.sound.sampled.LineUnavailableException;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;

import static com.linkednest.network.passive.voice.VoiceProtocol.*;

public class VoiceClient {

    private static final long KEEPALIVE_SECONDS = 2;
    private static final long VIDEO_PACKET_PACE_NANOS = 200_000L; // 0.2 ms between video chunks

    private final String myId;
    private final VoiceCipher cipher;
    private final VoiceEventListener listener;

    private final AudioMixer mixer = new AudioMixer();
    private AudioCapture capture;
    private DatagramSocket socket;
    private ScheduledExecutorService keepAlive;

    private final AtomicBoolean active = new AtomicBoolean(false);
    private volatile boolean muted;
    private final AtomicLong seq = new AtomicLong();
    private final AtomicLong frameCounter = new AtomicLong();

    private final Map<String, ImageAssembly> assemblies = new HashMap<>();

    public VoiceClient(String myId, VoiceCipher cipher, VoiceEventListener listener) {
        this.myId = myId;
        this.cipher = cipher;
        this.listener = listener;
    }

    public void connect(InetSocketAddress server) throws IOException {
        socket = new DatagramSocket();
        socket.setReceiveBufferSize(1 << 20);
        socket.setSendBufferSize(1 << 20);
        socket.connect(server);
        active.set(true);

        send(CONNECTION, new byte[0]);

        Thread receiver = new Thread(this::receiveLoop, "voice-receive");
        receiver.setDaemon(true);
        receiver.start();

        keepAlive = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "voice-keepalive");
            t.setDaemon(true);
            return t;
        });
        keepAlive.scheduleAtFixedRate(() -> send(KEEPALIVE, new byte[0]),
                KEEPALIVE_SECONDS, KEEPALIVE_SECONDS, TimeUnit.SECONDS);

        try {
            mixer.start();
        } catch (LineUnavailableException | IllegalArgumentException e) {
            listener.onWarning("Could not open the speakers: " + e.getMessage());
        }
        try {
            capture = new AudioCapture(frame -> {
                if (!muted) {
                    send(AUDIO, frame);
                }
            });
            capture.start();
        } catch (LineUnavailableException | IllegalArgumentException e) {
            capture = null;
            listener.onWarning("Could not open the microphone: " + e.getMessage());
        }
    }

    public void disconnect() {
        shutdown(true);
    }

    private void shutdown(boolean tellServer) {
        if (!active.compareAndSet(true, false)) {
            return;
        }
        if (tellServer) {
            send(DISCONNECTION, new byte[0]);
        }
        if (keepAlive != null) {
            keepAlive.shutdownNow();
        }
        if (capture != null) {
            capture.stop();
        }
        mixer.stop();
        if (socket != null) {
            socket.close();
        }
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public void sendImage(byte[] image) {
        if (image == null || image.length == 0 || !active.get()) {
            return;
        }
        int count = (image.length + DATA_SIZE - 1) / DATA_SIZE;
        if (count == 0 || count > ImageAssembly.MAX_PACKETS) {
            return;
        }

        long frameId = frameCounter.incrementAndGet();

        // First 4 bytes = count (expected by CallServer.py), next 4 bytes = exact image byte length
        byte[] startPayload = ByteBuffer.allocate(8)
                .putInt(count)
                .putInt(image.length)
                .array();
        send(IMAGE_START, startPayload, frameHeader(frameId, 0, count));

        for (int i = 0; i < count && active.get(); i++) {
            int from = i * DATA_SIZE;
            byte[] chunk = Arrays.copyOfRange(image, from, Math.min(from + DATA_SIZE, image.length));
            send(VIDEO, chunk, frameHeader(frameId, i + 1, count));
            if (VIDEO_PACKET_PACE_NANOS > 0) {
                LockSupport.parkNanos(VIDEO_PACKET_PACE_NANOS);
            }
        }
    }

    public void sendStoppedCamera() {
        send(STOPPED_CAMERA, new byte[0]);
    }

    private void send(byte type, byte[] data) {
        send(type, data, seq.incrementAndGet());
    }

    private void send(byte type, byte[] data, long header) {
        if (!active.get() && type != DISCONNECTION) {
            return;
        }
        try {
            byte[] packet = cipher.seal(encode(type, myId, header, data));
            socket.send(new DatagramPacket(packet, packet.length));
        } catch (IOException | RuntimeException ignored) {
        }
    }

    private void receiveLoop() {
        byte[] buf = new byte[PACKET_SIZE];
        DatagramPacket dp = new DatagramPacket(buf, buf.length);

        while (active.get()) {
            try {
                dp.setLength(buf.length);
                socket.receive(dp);
            } catch (SocketException e) {
                if (active.get()) {
                    Object remote = socket.getRemoteSocketAddress();
                    String why = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                    if (e instanceof java.net.PortUnreachableException) {
                        why += " - nothing is listening at " + remote;
                    }
                    shutdown(false);
                    listener.onError("Voice connection lost: " + why);
                }
                return;
            } catch (IOException e) {
                continue;
            }

            if (dp.getLength() != PACKET_SIZE) {
                continue;
            }
            try {
                handle(decode(cipher.open(Arrays.copyOf(buf, PACKET_SIZE))));
            } catch (RuntimeException ignored) {
            }
        }
    }

    private void handle(Packet p) {
        switch (p.type) {
            case CONNECTION:
                if (!p.id.equals(myId)) {
                    listener.onParticipantJoined(p.id);
                }
                break;

            case DISCONNECTION:
                mixer.remove(p.id);
                assemblies.remove(p.id);
                listener.onParticipantLeft(p.id);
                break;

            case AUDIO:
                if (!p.id.equals(myId)) {
                    mixer.push(p.id, p.data);
                }
                break;

            case IMAGE_START: {
                ByteBuffer bb = ByteBuffer.wrap(p.data);
                int count = bb.getInt();
                int exactLen = bb.remaining() >= 4 ? bb.getInt() : -1;
                long frameId = frameOf(p.seq);

                if (count > 0 && count <= ImageAssembly.MAX_PACKETS) {
                    ImageAssembly existing = assemblies.get(p.id);
                    if (existing == null || existing.frameId() != frameId) {
                        existing = new ImageAssembly(frameId, count);
                        assemblies.put(p.id, existing);
                    }
                    existing.setExactByteLength(exactLen);
                }
                break;
            }

            case VIDEO: {
                long frameId = frameOf(p.seq);
                int total = totalOf(p.seq);
                if (total <= 0 || total > ImageAssembly.MAX_PACKETS) {
                    break;
                }

                ImageAssembly a = assemblies.get(p.id);
                if (a == null || a.frameId() != frameId) {
                    a = new ImageAssembly(frameId, total);
                    assemblies.put(p.id, a);
                }

                int state = a.add(p);
                if (state == ImageAssembly.COMPLETE) {
                    assemblies.remove(p.id);
                    listener.onVideoFrame(p.id, a.bytes());
                } else if (state == ImageAssembly.BROKEN) {
                    assemblies.remove(p.id);
                }
                break;
            }

            case STOPPED_CAMERA:
                assemblies.remove(p.id);
                listener.onCameraStopped(p.id);
                break;

            case ALREADY_CONNECTED:
                shutdown(false);
                listener.onAlreadyConnected();
                break;

            case KEEPALIVE:
            default:
                break;
        }
    }
}