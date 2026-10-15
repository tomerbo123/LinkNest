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
        JSONArray args = new JSONArray();
        args.put(friendId);

        String payload = buildLnpMessage(299, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);
        System.out.println(responseString);

        return new JSONArray(parseLnpResponseData(responseString)).getString(0);
    }

    public JSONArray fetchMessages(String conv_id, int beforeID) throws Exception {
        JSONArray args = new JSONArray();
        args.put(conv_id);
        args.put(beforeID);

        String payload = buildLnpMessage(300, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return new JSONArray(parseLnpResponseData(responseString));
    }

    public void setMuted(String conv_id, boolean muted) throws Exception {
        JSONArray args = new JSONArray();
        args.put(conv_id);
        args.put(muted);

        String payload = buildLnpMessage(302, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);
    }

    public int sendMessage(String conv_id, String text) throws Exception {
        JSONArray args = new JSONArray();
        args.put(conv_id);
        args.put(text);

        String payload = buildLnpMessage(301, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return parseLnpResponseCode(responseString);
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