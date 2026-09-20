package co.il.communication;

import javafx.application.Platform;
import org.json.JSONArray;

public class PassiveMessageHandler {

    public static void handle(int code, String rawMessage) {
        try {
            String[] parts = rawMessage.split("\n", 3);
            JSONArray data = new JSONArray(parts[2]);

            switch (code) {
                default:
                    System.out.println("Unhandled passive code: " + code);
            }
        } catch (Exception e) {
            System.err.println("Error processing passive message: " + e.getMessage());
        }
    }

    private static void handleIncomingMessage(JSONArray data) {
        String sender = data.getString(0);
        String text = data.getString(1);

        System.out.println("New message from " + sender + ": " + text);

        Platform.runLater(() -> {
            // TODO: Append to chat UI, show notification badge, etc.
        });
    }

    private static void handleFriendRequest(JSONArray data) {

    }
}