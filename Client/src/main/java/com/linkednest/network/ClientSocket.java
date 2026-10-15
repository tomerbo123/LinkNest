package com.linkednest.network;

import com.linkednest.network.passive.PassiveMessages;
import com.linkednest.utils.security.Cryptography;
import org.json.JSONArray;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.Socket;

import static com.linkednest.network.ClientUtils.*;

public class ClientSocket {

    private static String serverAddress;
    private static int serverPort;
    private static Socket socket;
    private static DataOutputStream out;
    private static DataInputStream in;

    private static Cryptography crypto;

    public static String lastReceivedMessage;
    public static final Object lock = new Object();

    private static final int PASSIVE_CODE = 402;

    public static void connect(String serverAddress, int serverPort) {
        try {
            ClientSocket.serverAddress = serverAddress;
            ClientSocket.serverPort = serverPort;
            socket = new Socket(serverAddress, serverPort);
            out = new DataOutputStream(socket.getOutputStream());
            in = new DataInputStream(socket.getInputStream());
            lastReceivedMessage = null;
        } catch (Exception e) {
            System.err.println("An error occurred in connect: " + e.toString());
        }
    }

    public static void setCryptography(Cryptography c) {
        crypto = c;
    }

    // Synchronized to prevent Watchdog and UI from writing at the exact same millisecond
    public static synchronized void sendMessage(byte[] message) throws Exception {
        if (out != null) {
            out.write(message);
            out.flush();
        } else {
            throw new Exception("Connection not established.");
        }
    }

    public static void send(byte[] message) throws Exception {
        if (crypto == null) throw new Exception("Cryptography not initialized");
        byte[] final_message = crypto.encryptWithSymmetricKey(message);
        sendMessage(final_message);
    }

    public static String sendReceive(byte[] message) throws Exception {
        synchronized (lock) {
            lastReceivedMessage = null;
        }
        System.out.println("[CLIENT] Sending message to server...");
        send(message);
        return waitForResponse(5000);
    }

    public static byte[] receiveMessage() throws Exception {
        if (in == null) throw new Exception("Connection not established.");

        ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];

        int bytesRead = in.read(buffer);

        if (bytesRead == -1) {
            throw new Exception("Server disconnected unexpectedly.");
        }

        while (bytesRead != -1) {
            byteStream.write(buffer, 0, bytesRead);
            if (bytesRead < buffer.length) break;
            bytesRead = in.read(buffer);
        }
        return byteStream.toByteArray();
    }

    // --- Background Threads ---

    public static void startBackgroundTasks() {
        startListenerThread();
        startWatchdogThread();
    }

    private static void startListenerThread() {
        new Thread(() -> {
            System.out.println("[LISTENER] Thread started successfully.");
            while (isConnected()) {
                try {
                    byte[] raw = receiveMessage();
                    System.out.println("[LISTENER] Received " + raw.length + " bytes from server. Decrypting...");

                    byte[] decrypted = crypto.decryptWithSymmetricKey(raw);
                    String message = decode(decrypted);
                    System.out.println("[LISTENER] Decrypted message: \n" + message);

                    int code = parseLnpResponseCode(message);

                    if (code == PASSIVE_CODE) {
                        try {
                            int subCode = parsePassiveSubCode(message);
                            if (subCode == -1) {
                                System.err.println("[LISTENER] Malformed passive message, ignoring.");
                            } else {
                                PassiveMessages.dispatch(subCode, parsePassiveData(message));
                            }
                        } catch (Exception e) {
                            System.err.println("[LISTENER] Bad passive message: " + e.getMessage());
                            e.printStackTrace();
                        }
                    } else {
                        System.out.println("[LISTENER] Normal response. Waking up UI thread.");
                        synchronized (lock) {
                            lastReceivedMessage = message;
                            lock.notifyAll();
                        }
                    }
                } catch (Exception e) {
                    System.err.println("[LISTENER ERROR] Thread stopped: " + e.getMessage());
                    e.printStackTrace();
                    close();
                    break;
                }
            }
        }).start();
    }

    private static void startWatchdogThread() {
        new Thread(() -> {
            try {
                while (isConnected()) {
                    Thread.sleep(20000);
                    String payload = buildLnpMessage(900, new JSONArray());
                    send(encode(payload));
                }
            } catch (Exception e) {
                System.err.println("Watchdog thread stopped: " + e.getMessage());
            }
        }).start();
    }

    public static String waitForResponse(long timeoutMillis) throws InterruptedException {
        synchronized (lock) {
            long startTime = System.currentTimeMillis();
            while (lastReceivedMessage == null) {
                long elapsed = System.currentTimeMillis() - startTime;
                long remaining = timeoutMillis - elapsed;
                if (remaining <= 0) {
                    System.err.println("[CLIENT] waitForResponse timed out after " + timeoutMillis + "ms!");
                    break;
                }
                lock.wait(remaining);
            }
            String result = lastReceivedMessage;
            lastReceivedMessage = null;
            return result;
        }
    }

    public static byte[] encode(String input) {
        return input.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    public static String decode(byte[] byteArray) {
        return new String(byteArray, java.nio.charset.StandardCharsets.UTF_8);
    }

    public static void close() {
        try {
            if (socket != null) socket.close();
            if (out != null) out.close();
            if (in != null) in.close();
        } catch (Exception e) {}
    }

    public static boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }
}