package com.linkednest.service;

import com.linkednest.network.ClientSocket;
import com.linkednest.model.Message;
import org.json.JSONArray;
import org.json.JSONObject;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static com.linkednest.network.ClientUtils.*;

public class MessageService implements IService{

    public String fetchConversationId(String friendId) throws Exception {
        JSONObject data = new JSONObject();
        data.put("friend_id", friendId);

        JSONObject response = ClientSocket.sendRequest("GET_CONVERSATION_ID", data);
        System.out.println(response);

        if (isOk(response)) {
            return getResponseData(response).getString("conversation_id");
        }
        return null;
    }

    public JSONArray fetchMessages(String conv_id, int beforeID) throws Exception {
        JSONObject data = new JSONObject();
        data.put("chat_id", conv_id);
        data.put("before_id", beforeID);

        JSONObject response = ClientSocket.sendRequest("FETCH_CHATS_REQUEST", data);
        if (isOk(response)) {
            return getResponseData(response).getJSONArray("messages");
        }
        return new JSONArray();
    }

    public boolean setMuted(String conv_id, boolean muted) throws Exception {
        JSONObject data = new JSONObject();
        data.put("chat_id", conv_id);
        data.put("muted", muted);

        JSONObject response = ClientSocket.sendRequest("SET_MUTED_REQUEST", data);
        return isOk(response);
    }

    public boolean sendMessage(String conv_id, String text) throws Exception {
        JSONObject data = new JSONObject();
        data.put("chat_id", conv_id);
        data.put("text", text);

        JSONObject response = ClientSocket.sendRequest("SENDING_MESSAGE_REQUEST", data);
        return isOk(response);
    }

    public static List<Message> parseMessages(JSONArray json) {
        List<Message> messages = new ArrayList<>();
        for (int i = 0; i < json.length(); i++) {
            JSONObject obj = json.getJSONObject(i);
            String text = obj.getString("text");
            String sentBy = obj.getString("sentBy");
            String senderName = obj.getString("senderName");
            int id = obj.getInt("id");
            LocalDateTime sentAt = obj.has("sentAt")
                    ? parseDate(obj.getString("sentAt"))
                    : LocalDateTime.now();
            messages.add(new Message(text, sentAt, sentBy, senderName, id));
        }
        return messages;
    }

    private static LocalDateTime parseDate(String value) {
        try {
            return LocalDateTime.ofInstant(Instant.parse(value), ZoneId.systemDefault());
        } catch (Exception e) {
            try {
                return LocalDateTime.parse(value);
            } catch (Exception ignored) {
                return LocalDateTime.now();
            }
        }
    }
}