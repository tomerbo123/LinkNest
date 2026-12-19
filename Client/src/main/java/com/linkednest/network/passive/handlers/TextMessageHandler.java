package com.linkednest.network.passive.handlers;


import com.linkednest.model.Message;
import com.linkednest.model.User;
import com.linkednest.network.passive.IncomingMessages;
import com.linkednest.network.passive.Notifications;
import com.linkednest.service.MessageService;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;
import java.util.Objects;

public class TextMessageHandler extends PassiveMessageHandler {

    public static final String TYPE = "PUSH_TEXT_MESSAGE";

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public void handle(JSONObject data) {
        JSONArray messageArray;
        if (data.has("messages")) {
            messageArray = data.getJSONArray("messages");
        } else if (data.has("message")) {
            messageArray = new JSONArray().put(data.getJSONObject("message"));
        } else {
            messageArray = new JSONArray().put(data);
        }

        if (messageArray.isEmpty()) {
            return;
        }

        JSONObject first = messageArray.getJSONObject(0);
        String chatId = first.getString("chatId");

        List<Message> messages = MessageService_parse(messageArray);
        messages.removeIf(Message::isSentByMe);
        if (messages.isEmpty()) {
            return;
        }

        boolean shownInOpenChat = IncomingMessages.deliver(chatId, messages);
        boolean isMuted = data.optBoolean("muted", false) || IncomingMessages.isMuted(chatId);

        if (!shownInOpenChat && !isMuted) {
            Message last = messages.get(messages.size() - 1);
            Notifications.show(last.getSenderName(), last.getText());
        }
    }

    private static List<Message> MessageService_parse(JSONArray data) {
        return new java.util.ArrayList<>(MessageService.parseMessages(data));
    }
}