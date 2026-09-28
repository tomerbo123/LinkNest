package co.il.messagehandling;

import co.il.communication.ClientSocket;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static co.il.communication.ClientUtils.*;

/**
 * Everything DM-related that talks to the backend. Network calls are TODO
 * stubs, same pattern as FriendService.
 *
 * Expected JSON shape for each message in the array (adjust parseMessages
 * if your server differs):
 *   { "text": "hello", "sentAt": "2026-09-28T14:05:00Z", "sentByMe": true }
 */
public class MessageService {

    public JSONArray fetchMessages(String friendId, int beforeID) throws Exception {
        JSONArray args = new JSONArray();
        args.put(friendId);
        args.put(beforeID);

        String payload = buildLnpMessage(300, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return new JSONArray(parseLnpResponseData(responseString));
    }

    public int sendMessage(String friendId, String text) throws Exception {
        JSONArray args = new JSONArray();
        args.put(friendId);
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
            boolean sentByMe = obj.getBoolean("sentByMe");
            int id = obj.getInt("id");
            LocalDateTime sentAt = obj.has("sentAt")
                    ? parseDate(obj.getString("sentAt"))
                    : LocalDateTime.now();
            messages.add(new Message(text, sentAt, sentByMe, id));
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