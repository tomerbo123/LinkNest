package com.linkednest.network.passive.voice.audio;

import com.linkednest.network.passive.voice.VoiceProtocol;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import java.util.function.Consumer;

/** Reads the microphone and hands out exact 640-byte (20 ms) frames. */
public final class AudioCapture {

    static final AudioFormat FORMAT = new AudioFormat(VoiceProtocol.SAMPLE_RATE, 16, 1, true, false);

    private final Consumer<byte[]> onFrame;
    private TargetDataLine line;
    private volatile boolean running;

    public AudioCapture(Consumer<byte[]> onFrame) {
        this.onFrame = onFrame;
    }

    public void start() throws LineUnavailableException {
        line = AudioSystem.getTargetDataLine(FORMAT);
        line.open(FORMAT, VoiceProtocol.DATA_SIZE * 4);
        line.start();
        running = true;

        Thread t = new Thread(() -> {
            byte[] buf = new byte[VoiceProtocol.DATA_SIZE];
            while (running) {
                int filled = 0;
                while (filled < buf.length && running) {
                    int n = line.read(buf, filled, buf.length - filled);
                    if (n <= 0) {
                        break; // line closed
                    }
                    filled += n;
                }
                if (filled == buf.length) {
                    onFrame.accept(buf.clone());
                }
            }
        }, "voice-capture");
        t.setDaemon(true);
        t.start();
    }

    public void stop() {
        running = false;
        if (line != null) {
            line.stop();
            line.close(); // also unblocks a pending read()
        }
    }
}