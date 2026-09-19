package co.il.communication;

import android.os.Build;

import javax.crypto.*;
import javax.crypto.spec.SecretKeySpec;
import javax.crypto.spec.GCMParameterSpec;

import java.io.Serializable;
import java.security.*;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.*;
import java.util.Base64;

public class Cryptography implements Serializable {
    private final PublicKey serverPublicKey;
    private final SecretKey symmetricKey;

    public Cryptography(String serverPublicKeyPem) throws Exception {
        this.serverPublicKey = loadPublicKey(serverPublicKeyPem);
        this.symmetricKey = generateSymmetricKey();
    }

    private PublicKey loadPublicKey(String pem) throws Exception {
        try {
            String cleanedPem = pem
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replaceAll("\\s+", "");

            byte[] decodedKey = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                decodedKey = Base64.getDecoder().decode(cleanedPem);
            }
            assert decodedKey != null;
            // Note: 294 bytes is specific to 2048-bit keys in SubjectPublicKeyInfo format
            if (decodedKey.length != 294) {
                throw new IllegalArgumentException("Invalid public key length: " + decodedKey.length);
            }
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(decodedKey);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return (RSAPublicKey)keyFactory.generatePublic(keySpec);
        } catch (Exception e) {
            throw new Exception("Failed to load public key: " + e.getMessage(), e);
        }
    }

    private SecretKey generateSymmetricKey() {
        byte[] keyBytes = new byte[32]; // 256-bit AES key
        new SecureRandom().nextBytes(keyBytes);
        return new SecretKeySpec(keyBytes, "AES");
    }

    public byte[] encryptWithPublicKey(byte[] data) throws Exception {
        // MATCHING PYTHON: We must explicitly set MGF1 to use SHA-256
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPPadding");
        OAEPParameterSpec oaepParams = new OAEPParameterSpec(
                "SHA-256", 
                "MGF1", 
                MGF1ParameterSpec.SHA256, 
                PSource.PSpecified.DEFAULT
        );
        cipher.init(Cipher.ENCRYPT_MODE, serverPublicKey, oaepParams);
        return cipher.doFinal(data);
    }

    public byte[] encryptWithSymmetricKey(byte[] data) throws Exception {
        // GCM uses a 12-byte nonce instead of a 16-byte IV
        byte[] nonce = new byte[12];
        new SecureRandom().nextBytes(nonce);
        
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        // 128 is the authentication tag length in bits (standard for GCM)
        GCMParameterSpec spec = new GCMParameterSpec(128, nonce);

        cipher.init(Cipher.ENCRYPT_MODE, symmetricKey, spec);
        byte[] encryptedData = cipher.doFinal(data);

        byte[] combined = new byte[nonce.length + encryptedData.length];
        System.arraycopy(nonce, 0, combined, 0, nonce.length);
        System.arraycopy(encryptedData, 0, combined, nonce.length, encryptedData.length);
        return combined;
    }

    public byte[] decryptWithSymmetricKey(byte[] encryptedData) throws Exception {
        byte[] nonce = new byte[12];
        byte[] ciphertext = new byte[encryptedData.length - 12];

        System.arraycopy(encryptedData, 0, nonce, 0, nonce.length);
        System.arraycopy(encryptedData, nonce.length, ciphertext, 0, ciphertext.length);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        GCMParameterSpec spec = new GCMParameterSpec(128, nonce);

        cipher.init(Cipher.DECRYPT_MODE, symmetricKey, spec);
        // This will automatically throw an exception if the data was tampered with
        return cipher.doFinal(ciphertext); 
    }

    public SecretKey getSymmetricKey() {
        return symmetricKey;
    }
}