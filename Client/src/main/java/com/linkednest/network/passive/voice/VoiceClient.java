package com.linkednest.network.passive.voice;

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

import static com.linkednest.network.passive.voice.VoiceProtocol.*;

public class VoiceClient {

    private static final long KEEPALIVE_SECONDS = 2;

    private final String myId;
    private final VoiceCipher cipher;
    private final VoiceEventListener listener;

    private final AudioMixer mixer = new AudioMixer();
    private AudioCapture capture;
    private DatagramSocket socket;
    private ScheduledExecutorService keepAlive;

    private final AtomicBoolean active = new AtomicBoolean(false);
    private volatile boolean muted;
    private final AtomicLong seq = new AtomicLong(); // goes in the header's long

    // only touched by the receive thread
    private final Map<String, ImageAssembly> assemblies = new HashMap<>();

    public VoiceClient(String myId, VoiceCipher cipher, VoiceEventListener listener) {
        this.myId = myId;
        this.cipher = cipher;
        this.listener = listener;
    }

    // ------------------------------------------------------------------ lifecycle

    public void connect(InetSocketAddress server) throws IOException {
        socket = new DatagramSocket();
        socket.connect(server); // also makes the OS drop datagrams from anyone else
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

        // A missing mic or speaker shouldn't end the call: you can still listen / still talk.
        try {
            mixer.start();
        } catch (LineUnavailableException | IllegalArgumentException e) {
            listener.onError("Could not open the speakers: " + e.getMessage());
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
            listener.onError("Could not open the microphone: " + e.getMessage());
        }
    }

    /** Leaves the call. Safe to call more than once. */
    public void disconnect() {
        shutdown(true);
    }

    private void shutdown(boolean tellServer) {
        if (!active.compareAndSet(true, false)) {
            return;
        }
        if (tellServer) {
            send(DISCONNECTION, new byte[0]); // sent while the socket is still open
        }
        if (keepAlive != null) {
            keepAlive.shutdownNow();
        }
        if (capture != null) {
            capture.stop();
        }
        mixer.stop();
        if (socket != null) {
            socket.close(); // unblocks the receive thread
        }
    }

    // ------------------------------------------------------------------ outgoing

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    /**
     * Sends one picture (JPEG/PNG bytes): IMAGE_START with the packet count,
     * then the picture in 640-byte VIDEO packets. Keep pictures small
     * (e.g. 320x240 JPEG), every 640 bytes is one UDP packet.
     */
    public void sendImage(byte[] image) {
        int count = (image.length + DATA_SIZE - 1) / DATA_SIZE;
        send(IMAGE_START, ByteBuffer.allocate(4).putInt(count).array());
        for (int i = 0; i < count; i++) {
            int from = i * DATA_SIZE;
            send(VIDEO, Arrays.copyOfRange(image, from, Math.min(from + DATA_SIZE, image.length)));
        }
    }

    public void sendStoppedCamera() {
        send(STOPPED_CAMERA, new byte[0]);
    }

    private void send(byte type, byte[] data) {
        if (!active.get() && type != DISCONNECTION) {
            return;
        }
        try {
            byte[] packet = cipher.seal(encode(type, myId, seq.incrementAndGet(), data));
            socket.send(new DatagramPacket(packet, packet.length));
        } catch (IOException | RuntimeException e) {
            // UDP: a lost send is not worth interrupting the call for
        }
    }

    // ------------------------------------------------------------------ incoming

    private void receiveLoop() {
        byte[] buf = new byte[PACKET_SIZE];
        DatagramPacket dp = new DatagramPacket(buf, buf.length);

        while (active.get()) {
            try {
                dp.setLength(buf.length); // receive() shrinks it to the last packet's size
                socket.receive(dp);
            } catch (SocketException e) {
                if (active.get()) {
                    Object remote = socket.getRemoteSocketAddress();
                    String why = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                    if (e instanceof java.net.PortUnreachableException) {
                        // a connected UDP socket reports "ICMP port unreachable" this way, usually with no message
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
                continue; // not one of ours
            }
            try {
                handle(decode(cipher.open(Arrays.copyOf(buf, PACKET_SIZE))));
            } catch (RuntimeException e) {
                // bad/forged/corrupt packet: drop it, keep the call alive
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
                int count = ByteBuffer.wrap(p.data).getInt();
                if (count > 0 && count <= ImageAssembly.MAX_PACKETS) {
                    assemblies.put(p.id, new ImageAssembly(count)); // replaces any half-finished picture
                }
                break;
            }

            case VIDEO: {
                ImageAssembly a = assemblies.get(p.id);
                if (a != null && a.add(p.data)) {
                    assemblies.remove(p.id);
                    listener.onVideoFrame(p.id, a.bytes());
                }
                break;
            }

            case STOPPED_CAMERA:
                assemblies.remove(p.id);
                listener.onCameraStopped(p.id);
                break;

            case ALREADY_CONNECTED:
                // Don't send DISCONNECTION here: same identifier, it could kick the OTHER session.
                shutdown(false);
                listener.onAlreadyConnected();
                break;

            case KEEPALIVE:
            default:
                break;
        }
    }

    /** Collects the VIDEO packets of one picture. ASSUMES they arrive in order (the protocol has no sequence number). */
    private static final class ImageAssembly {
        static final int MAX_PACKETS = 512; // 320 KB, far more than a small webcam JPEG

        private final byte[] buffer;
        private int received;
        private final int expected;

        ImageAssembly(int expected) {
            this.expected = expected;
            this.buffer = new byte[expected * DATA_SIZE];
        }

        /** @return true once the picture is complete */
        boolean add(byte[] data) {
            System.arraycopy(data, 0, buffer, received * DATA_SIZE, DATA_SIZE);
            received++;
            return received == expected;
        }

        /** The last packet is zero-padded; JPEG ends in FF D9 and PNG in 82, so trailing zeros are never picture data. */
        byte[] bytes() {
            int end = buffer.length;
            while (end > 0 && buffer[end - 1] == 0) {
                end--;
            }
            return Arrays.copyOf(buffer, end);
        }
    }
}