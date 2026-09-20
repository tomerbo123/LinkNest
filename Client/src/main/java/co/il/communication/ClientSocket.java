package co.il.communication;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.net.Socket;
import java.net.SocketTimeoutException;


//this is a class to handle every communication needed in TCP.
public class ClientSocket {

    private static String serverAddress;
    private static int serverPort;
    private static Socket socket;
    private static DataOutputStream out;
    private static DataInputStream in;

    private static Cryptography crypto;

    public static String lastReceivedMessage;
    public static final Object lock = new Object();

    //
    public static void connect(String serverAddress, int serverPort){
        try{
            ClientSocket.serverAddress = serverAddress;
            ClientSocket.serverPort = serverPort;
            socket = new Socket(serverAddress, serverPort);
            out = new DataOutputStream(socket.getOutputStream());
            in = new DataInputStream(socket.getInputStream());
            lastReceivedMessage = null;
        }
        catch (Exception e){
            System.err.println("an error occurred in connect: " + e.toString());
        }

    }

    public static void sendMessage(byte[] message) throws Exception{
        if (out!=null) {
            out.write(message);
            out.flush();
        }
        else{
            throw new Exception("Connection not established. Call connect() first.");
        }
    }

    public static byte[] receiveMessage() throws Exception {
        if (in != null) {
            ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int bytesRead;

            try {
                while ((bytesRead = in.read(buffer)) != -1) {
                    byteStream.write(buffer, 0, bytesRead);
                    if (bytesRead < buffer.length) {
                        break;
                    }
                }
                return byteStream.toByteArray();

            } catch (SocketTimeoutException e) {
                System.err.println("Socket timeout occurred: " + e.getMessage());
            } catch (Exception e) {
                System.err.println("Exception while receiving message: " + e.getMessage());
            }

            return new byte[0];
        } else {
            throw new Exception("Connection not established. Call connect() first.");
        }
    }

    public static void send(byte[] message) throws Exception {
        if (crypto == null) throw new Exception("Cryptography not initialized");
        byte[] final_message = crypto.encryptWithSymmetricKey(message);
        sendMessage(final_message);
        synchronized (lock) {
            lastReceivedMessage = null;
        }
    }

    public static byte[] receive() throws Exception {
        if (crypto == null) throw new Exception("Cryptography not initialized");
        byte[] msg = receiveMessage();
        return crypto.decryptWithSymmetricKey(msg);
    }
    public static byte[] sendReceive(byte[] message) throws Exception {
        send(message);
        byte[] msg = receiveMessage();
        return crypto.decryptWithSymmetricKey(msg);
    }

    public static byte[] encode(String input) {
        return input.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    public static String decode(byte[] byteArray) {
        return new String(byteArray, java.nio.charset.StandardCharsets.UTF_8);
    }

    public static String waitForResponse() throws InterruptedException{
        return waitForResponse(3000);
    }
    public static String waitForResponse(long timeoutMillis) throws InterruptedException {
        synchronized (lock) {
            long startTime = System.currentTimeMillis();
            while (lastReceivedMessage == null) {
                long elapsed = System.currentTimeMillis() - startTime;
                long remaining = timeoutMillis - elapsed;
                if (remaining <= 0) break;
                lock.wait(remaining);
            }

            return lastReceivedMessage;
        }
    }
    public static void close() {
        try {
            if (socket != null) socket.close();
            if (out != null) out.close();
            if (in != null) in.close();
        } catch (Exception e) {
            System.err.println("An error occurred while closing: " + e);
        }
    }

    public static void setCryptography(Cryptography c) {
        crypto = c;
    }
    public static boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }
}
