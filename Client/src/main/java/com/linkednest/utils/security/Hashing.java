package com.linkednest.utils.security;

import java.security.MessageDigest;

public class Hashing {

    //a md5 function made for 1 reason: to send the password hashed for security.
    public static String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : digest) {
                String hex = Integer.toHexString(0xFF & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            System.out.println("agreed hashed string is: "+hexString.toString());
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException("Failed to make MD5 hash", e);
        }
    }
}