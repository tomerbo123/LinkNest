package com.linkednest.network.passive.voice;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class VoiceProtocol {

    public static final byte CONNECTION = 0x01;
    public static final byte DISCONNECTION = 0x02;
    public static final byte AUDIO = 0x03;
    public static final byte VIDEO = 0x04;
    public static final byte IMAGE_START = 0x05;
    public static final byte ALREADY_CONNECTED = 0x06;
    public static final byte STOPPED_CAMERA = 0x07;
    public static final byte KEEPALIVE = 0x08;

    public static final int OPENER_SIZE = 24;
    public static final int MAX_ID_BYTES = 15;
    private static final int ID_OFFSET = 1;
    private static final int SEQ_OFFSET = 16;

    public static final int DATA_SIZE = 640;
    public static final int PLAIN_SIZE = OPENER_SIZE + DATA_SIZE;    // 664
    public static final int TAG_SIZE = 16;
    public static final int IV_SIZE = 12;
    public static final int PACKET_SIZE = PLAIN_SIZE + TAG_SIZE + IV_SIZE; // 692

    public static final float SAMPLE_RATE = 16000f;
    public static final int FRAME_SAMPLES = DATA_SIZE / 2;           // 320 samples = 20 ms

    private VoiceProtocol() {
    }

    /** A decoded packet: its type, who it is from, the header's long, and the 640 data bytes. */
    public static final class Packet {
        public final byte type;
        public final String id;
        public final long seq;
        public final byte[] data;

        Packet(byte type, String id, long seq, byte[] data) {
            this.type = type;
            this.id = id;
            this.seq = seq;
            this.data = data;
        }
    }

    /** Builds the 664-byte plaintext block (before encryption). data may be shorter than 640; it is zero-padded. */
    public static byte[] encode(byte type, String id, long seq, byte[] data) {
        byte[] idBytes = id.getBytes(StandardCharsets.US_ASCII);
        if (idBytes.length > MAX_ID_BYTES) {
            throw new IllegalArgumentException("identifier longer than " + MAX_ID_BYTES + " bytes: " + id);
        }
        if (data.length > DATA_SIZE) {
            throw new IllegalArgumentException("data longer than " + DATA_SIZE + " bytes");
        }
        byte[] plain = new byte[PLAIN_SIZE];
        plain[0] = type;
        System.arraycopy(idBytes, 0, plain, ID_OFFSET, idBytes.length);
        ByteBuffer.wrap(plain).putLong(SEQ_OFFSET, seq); // big-endian, like struct '>q'
        System.arraycopy(data, 0, plain, OPENER_SIZE, data.length);
        return plain;
    }

    /** Parses a 664-byte plaintext block. */
    public static Packet decode(byte[] plain) {
        if (plain.length != PLAIN_SIZE) {
            throw new IllegalArgumentException("expected " + PLAIN_SIZE + " bytes, got " + plain.length);
        }
        int end = ID_OFFSET;
        while (end < ID_OFFSET + MAX_ID_BYTES && plain[end] != 0) {
            end++;
        }
        String id = new String(plain, ID_OFFSET, end - ID_OFFSET, StandardCharsets.US_ASCII);
        long seq = ByteBuffer.wrap(plain).getLong(SEQ_OFFSET);
        byte[] data = Arrays.copyOfRange(plain, OPENER_SIZE, PLAIN_SIZE);
        return new Packet(plain[0], id, seq, data);
    }
}