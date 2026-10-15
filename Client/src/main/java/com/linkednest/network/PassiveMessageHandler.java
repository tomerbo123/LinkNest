package com.linkednest.network;

import com.linkednest.model.Message;
import com.linkednest.service.MessageService;
import javafx.application.Platform;
import org.json.JSONArray;

import java.util.List;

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

        String chatId = data.getJSONObject(0).getString("chatId");
        List<Message> messages = MessageService.parseMessages(data);

        Platform.runLater(() -> IncomingMessages.deliver(chatId, messages));
    }

    private static void handleFriendRequest(JSONArray data) {

    }
}