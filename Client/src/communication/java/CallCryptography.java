package co.il.communication;

import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;

//a class to encrypt and decrypt using the server's AES key. used only in the UDP call.
public class CallCryptography {
    //creating a new random iv in every sending in order to have a more secured communication (without iv there could be patterns)
    //using padding so the message will have a fixed size.
    public static byte[] encryptWithSymmetricKey(byte[] data, SecretKey symmetricKey) throws Exception {
        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);
        Cipher cipher;
        cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");

        cipher.init(Cipher.ENCRYPT_MODE, symmetricKey, new IvParameterSpec(iv));
        byte[] encryptedData = cipher.doFinal(data);

        byte[] combined = new byte[iv.length + encryptedData.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(encryptedData, 0, combined, iv.length, encryptedData.length);
        return combined;
    }

    //finding the iv in the message (always the first 16 bytes), and the data
    //after getting the iv and the encrypted data it's possible to decrypt the data using the symmetric key.
    public static byte[] decryptWithSymmetricKey(byte[] encryptedData, SecretKey symmetricKey) throws Exception {
        byte[] iv = new byte[16];
        byte[] ciphertext = new byte[encryptedData.length - 16];

        System.arraycopy(encryptedData, 0, iv, 0, iv.length);
        System.arraycopy(encryptedData, iv.length, ciphertext, 0, ciphertext.length);

        Cipher cipher;
        cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");

        cipher.init(Cipher.DECRYPT_MODE, symmetricKey, new IvParameterSpec(iv));
        return cipher.doFinal(ciphertext);
    }
}