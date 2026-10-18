package com.linkednest.network.passive.voice.video;

import com.linkednest.network.passive.voice.VoiceProtocol;

import java.util.Arrays;

import static com.linkednest.network.passive.voice.VoiceProtocol.*;

public final class ImageAssembly {
    public static final int MAX_PACKETS = 512;
    public static final int PENDING = 0;
    public static final int COMPLETE = 1;
    public static final int BROKEN = -1;

    private final byte[] buffer;
    private final boolean[] receivedMask;
    private final long frameId;
    private final int expectedChunks;
    private int receivedCount;
    private int exactByteLength = -1;

    public ImageAssembly(long frameId, int expectedChunks) {
        this.frameId = frameId;
        this.expectedChunks = expectedChunks;
        this.buffer = new byte[expectedChunks * DATA_SIZE];
        this.receivedMask = new boolean[expectedChunks];
    }

    public long frameId() {
        return frameId;
    }

    public void setExactByteLength(int exactByteLength) {
        if (exactByteLength > 0 && exactByteLength <= buffer.length) {
            this.exactByteLength = exactByteLength;
        }
    }

    public int add(VoiceProtocol.Packet p) {
        long pktFrame = frameOf(p.seq);
        int chunkIdx = indexOf(p.seq) - 1; // 1-based on wire -> 0-based in array
        int total = totalOf(p.seq);

        if (pktFrame != frameId || total != expectedChunks || chunkIdx < 0 || chunkIdx >= expectedChunks) {
            return BROKEN;
        }

        if (!receivedMask[chunkIdx]) {
            receivedMask[chunkIdx] = true;
            System.arraycopy(p.data, 0, buffer, chunkIdx * DATA_SIZE, DATA_SIZE);
            receivedCount++;
        }

        return receivedCount == expectedChunks ? COMPLETE : PENDING;
    }

    public byte[] bytes() {
        if (exactByteLength > 0 && exactByteLength <= buffer.length) {
            return Arrays.copyOf(buffer, exactByteLength);
        }
        int end = buffer.length;
        while (end > 0 && buffer[end - 1] == 0) {
            end--;
        }
        return Arrays.copyOf(buffer, end);
    }
}