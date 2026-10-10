package com.linkednest.network;

import javafx.application.Platform;
import org.json.JSONArray;

/**
 * A passive ,essage handler to have handling for passive messages.
 */
public class PassiveMessageHandler {

    public static void handle(int code, String rawMessage) {
        try {
            String[] parts = rawMessage.split("\n", 4);
            String type = parts[2];
            JSONArray data = new JSONArray(parts[3]);

            switch (type) {
                case "410":
                    handleIncomingMessage(data);
                default:
                    System.out.println("Unhandled passive code: " + code);
            }
        } catch (Exception e) {
            System.err.println("Error processing passive message: " + e.getMessage());
        }
    }

    private static void handleIncomingMessage(JSONArray data) {

        Platform.runLater(() -> {
            // TODO: Append to chat UI, show notification badge, etc.
        });
    }

    private static void handleFriendRequest(JSONArray data) {

    }
}