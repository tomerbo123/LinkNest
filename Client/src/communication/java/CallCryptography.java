package co.il.communication;

import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class CallCryptography {

    public static byte[] encryptWithSymmetricKey(byte[] data, SecretKey symmetricKey) throws Exception {
        byte[] nonce = new byte[12];
        new SecureRandom().nextBytes(nonce);
        
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        GCMParameterSpec spec = new GCMParameterSpec(128, nonce);

        cipher.init(Cipher.ENCRYPT_MODE, symmetricKey, spec);
        byte[] encryptedData = cipher.doFinal(data);

        byte[] combined = new byte[nonce.length + encryptedData.length];
        System.arraycopy(nonce, 0, combined, 0, nonce.length);
        System.arraycopy(encryptedData, 0, combined, nonce.length, encryptedData.length);
        return combined;
    }

    public static byte[] decryptWithSymmetricKey(byte[] encryptedData, SecretKey symmetricKey) throws Exception {
        byte[] nonce = new byte[12];
        byte[] ciphertext = new byte[encryptedData.length - 12];

        System.arraycopy(encryptedData, 0, nonce, 0, nonce.length);
        System.arraycopy(encryptedData, nonce.length, ciphertext, 0, ciphertext.length);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        GCMParameterSpec spec = new GCMParameterSpec(128, nonce);

        cipher.init(Cipher.DECRYPT_MODE, symmetricKey, spec);
        return cipher.doFinal(ciphertext);
    }
}