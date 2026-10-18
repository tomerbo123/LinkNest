package com.linkednest.network.passive.voice.audio;

import com.linkednest.network.passive.voice.VoiceProtocol;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Arrays;

public interface VoiceCipher {

    byte[] seal(byte[] plain);
    byte[] open(byte[] packet);

    final class AesGcm implements VoiceCipher {

        private final SecretKeySpec key;
        private final SecureRandom random = new SecureRandom();

        public AesGcm(byte[] symmetricKey) {
            if (symmetricKey.length != 32) {
                throw new IllegalArgumentException("expected a 32-byte key, got " + symmetricKey.length);
            }
            this.key = new SecretKeySpec(symmetricKey, "AES");
        }

        // capture, keepalive and receive threads all use this, so serialize
        @Override
        public synchronized byte[] seal(byte[] plain) {
            try {
                byte[] iv = new byte[VoiceProtocol.IV_SIZE];
                random.nextBytes(iv);
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(VoiceProtocol.TAG_SIZE * 8, iv));
                byte[] encrypted = cipher.doFinal(plain); // ciphertext || tag
                byte[] packet = Arrays.copyOf(encrypted, encrypted.length + iv.length);
                System.arraycopy(iv, 0, packet, encrypted.length, iv.length);
                return packet;
            } catch (Exception e) {
                throw new IllegalStateException("encrypt failed", e);
            }
        }

        @Override
        public synchronized byte[] open(byte[] packet) {
            if (packet.length != VoiceProtocol.PACKET_SIZE) {
                throw new IllegalArgumentException("expected " + VoiceProtocol.PACKET_SIZE + " bytes, got " + packet.length);
            }
            try {
                int bodyLen = packet.length - VoiceProtocol.IV_SIZE;
                byte[] iv = Arrays.copyOfRange(packet, bodyLen, packet.length);
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(VoiceProtocol.TAG_SIZE * 8, iv));
                return cipher.doFinal(packet, 0, bodyLen);
            } catch (Exception e) {
                throw new IllegalStateException("decrypt failed", e);
            }
        }
    }
}