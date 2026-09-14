package co.il.communication;

import android.os.Build;

import javax.crypto.*;
import javax.crypto.spec.SecretKeySpec;
import javax.crypto.spec.IvParameterSpec;

import java.io.Serializable;
import java.security.*;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.*;
import java.util.Base64;


//this is a class to handle RSA and AES encryption in order to have a secured TCP communication with the server.
public class Cryptography implements Serializable {
    private final PublicKey serverPublicKey;
    private final SecretKey symmetricKey;

    public Cryptography(String serverPublicKeyPem) throws Exception {
        this.serverPublicKey = loadPublicKey(serverPublicKeyPem);
        this.symmetricKey = generateSymmetricKey();
    }

    //after receiving the bytes of the public key from the sever we need
    //to format it back to a key, this is the function to do so:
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

    //every client needs to generate his own AES key, this is the function that creates
    //a key in the size of 32 bytes.
    private SecretKey generateSymmetricKey() {
        byte[] keyBytes = new byte[32];
        new SecureRandom().nextBytes(keyBytes);
        return new SecretKeySpec(keyBytes, "AES");
    }

    //encryption with the public key, a function only used once in order to encrypt the symmetric
    //key on connecting to the server.
    public byte[] encryptWithPublicKey(byte[] data) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        cipher.init(Cipher.ENCRYPT_MODE, serverPublicKey);
        return cipher.doFinal(data);
    }

    //the encryption used in every sending in the clients code:
    //creating a new random iv in every sending in order to have a more secured communication (without iv there could be patterns)
    //using padding so the message will have a fixed size.
    public byte[] encryptWithSymmetricKey(byte[] data) throws Exception {
        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);
        Cipher cipher;
        cipher = Cipher.getInstance("AES/CBC/PKCS7Padding");

        cipher.init(Cipher.ENCRYPT_MODE, symmetricKey, new IvParameterSpec(iv));
        byte[] encryptedData = cipher.doFinal(data);

        byte[] combined = new byte[iv.length + encryptedData.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(encryptedData, 0, combined, iv.length, encryptedData.length);
        return combined;
    }

    //decryption with- the symmetric key is the function called upon each receiving.
    //finding the iv in the message (always the first 16 bytes), and the data
    //after getting the iv and the encrypted data it's possible to decrypt the data using the symmetric key.
    public byte[] decryptWithSymmetricKey(byte[] encryptedData) throws Exception {
        byte[] iv = new byte[16];
        byte[] ciphertext = new byte[encryptedData.length - 16];

        System.arraycopy(encryptedData, 0, iv, 0, iv.length);
        System.arraycopy(encryptedData, iv.length, ciphertext, 0, ciphertext.length);

        Cipher cipher;
        cipher = Cipher.getInstance("AES/CBC/PKCS7Padding");

        cipher.init(Cipher.DECRYPT_MODE, symmetricKey, new IvParameterSpec(iv));
        return cipher.doFinal(ciphertext);
    }

    public SecretKey getSymmetricKey() {
        return symmetricKey;
    }
}

