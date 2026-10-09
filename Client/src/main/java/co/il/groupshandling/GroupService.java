package co.il.groupshandling;

import co.il.communication.ClientSocket;
import co.il.friendshandling.Friend;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import static co.il.communication.ClientUtils.*;

public class GroupService {

    public JSONArray fetchGroups() throws Exception {
        JSONArray args = new JSONArray();

        String payload = buildLnpMessage(500, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        int statusCode = parseLnpResponseCode(responseString);

        if (statusCode == 400) {
            return new JSONArray(parseLnpResponseData(responseString));
        }
        return null;
    }

    public void createGroup(String name) throws Exception {
        JSONArray args = new JSONArray();
        args.put(name);

        String payload = buildLnpMessage(501, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);
    }

    public void joinGroup(String groupId) throws Exception {
        JSONArray args = new JSONArray();
        args.put(groupId);

        String payload = buildLnpMessage(502, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);
    }

    public void leaveGroup(String groupId) throws Exception {
        JSONArray args = new JSONArray();
        args.put(groupId);

        String payload = buildLnpMessage(0000, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);
    }

    public JSONArray fetchParticipants(String groupId) throws Exception {
        // TODO: real call
        return new JSONArray();
    }

    public JSONArray fetchChannels(String groupId) throws Exception {
        // TODO: real call
        return new JSONArray();
    }

    public void kickParticipant(String groupId, String userId) throws Exception {
        // TODO: real call (server should verify the caller is the owner)
        System.out.println("Kicking " + userId + " from group " + groupId);
    }

    public static List<Group> parseGroups(JSONArray json) {
        List<Group> groups = new ArrayList<>();
        for (int i = 0; i < json.length(); i++) {
            JSONObject o = json.getJSONObject(i);
            groups.add(new Group(o.optString("id"), o.optString("name", "Unnamed group"), o.optString("ownerId")));
        }
        return groups;
    }

    public static List<Friend> parseParticipants(JSONArray json) {
        List<Friend> participants = new ArrayList<>();
        for (int i = 0; i < json.length(); i++) {
            JSONObject o = json.getJSONObject(i);
            participants.add(new Friend(o.optString("id"), o.optString("username", "Unknown")));
        }
        return participants;
    }

    public static List<Channel> parseChannels(JSONArray json) {
        List<Channel> channels = new ArrayList<>();
        for (int i = 0; i < json.length(); i++) {
            JSONObject o = json.getJSONObject(i);
            boolean voice = "voice".equalsIgnoreCase(o.optString("type", "text"));
            channels.add(new Channel(o.optString("id"), o.optString("name", "channel"), voice));
        }
        return channels;
    }
}