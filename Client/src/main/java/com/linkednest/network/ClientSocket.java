package com.linkednest.network;

import com.linkednest.network.passive.PassiveMessages;
import com.linkednest.utils.security.Cryptography;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import static com.linkednest.network.ClientUtils.*;

public class ClientSocket {

    private static final int MAX_PAYLOAD_SIZE = 10 * 1024 * 1024; // 10 MB
    private static final long DEFAULT_TIMEOUT_MS = 5000;

    private static String serverAddress;
    private static int serverPort;
    private static Socket socket;
    private static DataOutputStream out;
    private static DataInputStream in;

    private static Cryptography crypto;

    private static final ConcurrentHashMap<String, CompletableFuture<JSONObject>> pendingRequests = new ConcurrentHashMap<>();

    public static void connect(String serverAddress, int serverPort) {
        try {
            ClientSocket.serverAddress = serverAddress;
            ClientSocket.serverPort = serverPort;
            socket = new Socket(serverAddress, serverPort);
            out = new DataOutputStream(socket.getOutputStream());
            in = new DataInputStream(socket.getInputStream());
            pendingRequests.clear();
        } catch (Exception e) {
            System.err.println("An error occurred in connect: " + e.toString());
        }
    }

    public static void setCryptography(Cryptography c) {
        crypto = c;
    }

    // Raw send/receive used only during the initial unframed RSA/AES handshake in Main.java
    public static synchronized void sendMessage(byte[] message) throws Exception {
        if (out != null) {
            out.write(message);
            out.flush();
        } else {
            throw new Exception("Connection not established.");
        }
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

    public static synchronized void sendFrame(byte[] encryptedPayload) throws Exception {
        if (out == null) {
            throw new Exception("Connection not established.");
        }
        out.writeInt(encryptedPayload.length);
        out.write(encryptedPayload);
        out.flush();
    }

    public static byte[] receiveFrame() throws Exception {
        if (in == null) {
            throw new Exception("Connection not established.");
        }
        int length = in.readInt();
        if (length <= 0 || length > MAX_PAYLOAD_SIZE) {
            throw new IOException("Invalid frame length: " + length);
        }
        byte[] payload = new byte[length];
        in.readFully(payload);
        return payload;
    }

    public static void sendEnvelope(JSONObject envelope) throws Exception {
        if (crypto == null) throw new Exception("Cryptography not initialized");
        byte[] plaintext = encode(envelope.toString());
        byte[] encrypted = crypto.encryptWithSymmetricKey(plaintext);
        sendFrame(encrypted);
    }

    public static JSONObject sendRequest(String type) throws Exception {
        return sendRequest(type, new JSONObject(), DEFAULT_TIMEOUT_MS);
    }

    public static JSONObject sendRequest(String type, JSONObject data) throws Exception {
        return sendRequest(type, data, DEFAULT_TIMEOUT_MS);
    }

    public static JSONObject sendRequest(String type, JSONObject data, long timeoutMillis) throws Exception {
        String reqId = UUID.randomUUID().toString();
        JSONObject envelope = buildEnvelope(type, reqId, data);

        CompletableFuture<JSONObject> future = new CompletableFuture<>();
        pendingRequests.put(reqId, future);

        try {
            System.out.println("[CLIENT] Sending " + type + " (req_id=" + reqId + ")");
            sendEnvelope(envelope);
            return future.get(timeoutMillis, TimeUnit.MILLISECONDS);
        } finally {
            pendingRequests.remove(reqId);
        }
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
                    byte[] raw = receiveFrame();
                    System.out.println("[LISTENER] Received " + raw.length + " bytes from server. Decrypting...");

                    byte[] decrypted = crypto.decryptWithSymmetricKey(raw);
                    String jsonText = decode(decrypted);
                    System.out.println("[LISTENER] Decrypted envelope: " + jsonText);

                    JSONObject envelope = new JSONObject(jsonText);
                    String type = getEnvelopeType(envelope);
                    String reqId = envelope.isNull("req_id") ? null : envelope.optString("req_id", null);

                    if (type.startsWith("PUSH_") || reqId == null || reqId.isEmpty()) {
                        try {
                            PassiveMessages.dispatch(type, getResponseData(envelope));
                        } catch (Exception e) {
                            System.err.println("[LISTENER] Bad passive message: " + e.getMessage());
                            e.printStackTrace();
                        }
                    } else {
                        CompletableFuture<JSONObject> future = pendingRequests.remove(reqId);
                        if (future != null) {
                            future.complete(envelope);
                        } else {
                            System.out.println("[LISTENER] Ignoring unmatched response for req_id=" + reqId);
                        }
                    }
                } catch (Exception e) {
                    System.err.println("[LISTENER ERROR] Thread stopped: " + e.getMessage());
                    e.printStackTrace();
                    failAllPending(e);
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
                    String reqId = UUID.randomUUID().toString();
                    JSONObject ping = buildEnvelope("PING", reqId, new JSONObject());
                    sendEnvelope(ping);
                }
            } catch (Exception e) {
                System.err.println("Watchdog thread stopped: " + e.getMessage());
            }
        }).start();
    }

    private static void failAllPending(Exception cause) {
        pendingRequests.forEach((id, future) -> future.completeExceptionally(cause));
        pendingRequests.clear();
    }

    public static byte[] encode(String input) {
        return input.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    public static String decode(byte[] byteArray) {
        return new String(byteArray, java.nio.charset.StandardCharsets.UTF_8);
    }

    public static void close() {
        failAllPending(new IOException("Socket closed"));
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