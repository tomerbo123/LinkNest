package com.linkednest.network.passive.voice.audio;

import com.linkednest.network.passive.voice.VoiceProtocol;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class AudioMixer {

    private static final int PREBUFFER = 3;    // 60 ms before a sender starts playing
    private static final int MAX_QUEUE = 12;   // 240 ms; older frames are dropped so delay can't grow

    private static final class Track {
        private final ArrayDeque<byte[]> queue = new ArrayDeque<>();
        private boolean primed;

        synchronized void push(byte[] frame) {
            queue.addLast(frame);
            while (queue.size() > MAX_QUEUE) {
                queue.pollFirst();
            }
            if (!primed && queue.size() >= PREBUFFER) {
                primed = true;
            }
        }

        synchronized byte[] next() {
            if (!primed) {
                return null;
            }
            byte[] frame = queue.pollFirst();
            if (frame == null) {
                primed = false; // underrun: wait to rebuild the buffer
            }
            return frame;
        }
    }

    private final Map<String, Track> tracks = new ConcurrentHashMap<>();
    private SourceDataLine line;
    private volatile boolean running;

    public void start() throws LineUnavailableException {
        line = AudioSystem.getSourceDataLine(AudioCapture.FORMAT);
        line.open(AudioCapture.FORMAT, VoiceProtocol.DATA_SIZE * 6);
        line.start();
        running = true;

        Thread t = new Thread(this::playbackLoop, "voice-playback");
        t.setDaemon(true);
        t.start();
    }

    public void push(String senderId, byte[] frame) {
        if (frame.length != VoiceProtocol.DATA_SIZE) {
            return;
        }
        tracks.computeIfAbsent(senderId, k -> new Track()).push(frame);
    }

    public void remove(String senderId) {
        tracks.remove(senderId);
    }

    public void stop() {
        running = false;
        if (line != null) {
            line.stop();
            line.close();
        }
        tracks.clear();
    }

    private void playbackLoop() {
        int[] sum = new int[VoiceProtocol.FRAME_SAMPLES];
        byte[] out = new byte[VoiceProtocol.DATA_SIZE];

        while (running) {
            java.util.Arrays.fill(sum, 0);
            for (Track track : tracks.values()) {
                byte[] f = track.next();
                if (f == null) {
                    continue;
                }
                for (int i = 0; i < sum.length; i++) {
                    sum[i] += (short) ((f[2 * i] & 0xFF) | (f[2 * i + 1] << 8));
                }
            }
            for (int i = 0; i < sum.length; i++) {
                int s = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, sum[i]));
                out[2 * i] = (byte) s;
                out[2 * i + 1] = (byte) (s >> 8);
            }
            try {
                line.write(out, 0, out.length); // silence when nobody is talking keeps the line fed
            } catch (RuntimeException e) {
                break; // line closed during shutdown
            }
        }
    }
}
