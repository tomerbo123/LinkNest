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

    public static final int CODE = 410;

    @Override
    public int code() {
        return CODE;
    }

    @Override
    public void handle(JSONArray data) {
        JSONObject first = data.getJSONObject(0);
        String chatId = first.getString("chatId");

        List<Message> messages = MessageService_parse(data);
        messages.removeIf(m -> Objects.equals(m.getSenderName(), User.id));
        if (messages.isEmpty()) {
            return;
        }

        boolean shownInOpenChat = IncomingMessages.deliver(chatId, messages);

        if (!shownInOpenChat) {
            Message last = messages.get(messages.size() - 1);
            Notifications.show(last.getSenderName(), last.getText());
        }
    }

    private static List<Message> MessageService_parse(JSONArray data) {
        return new java.util.ArrayList<>(MessageService.parseMessages(data));
    }
}