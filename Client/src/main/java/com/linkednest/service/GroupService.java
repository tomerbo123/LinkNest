package com.linkednest.service;

import com.linkednest.model.idables.Channel;
import com.linkednest.network.ClientSocket;
import com.linkednest.model.idables.Friend;
import com.linkednest.model.idables.Group;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import static com.linkednest.network.ClientUtils.*;

public class GroupService implements IService {

    private JSONArray data;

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

    public int createGroup(String name) throws Exception {
        JSONArray args = new JSONArray();
        args.put(name);

        String payload = buildLnpMessage(501, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return parseLnpResponseCode(responseString);
    }

    public int joinGroup(String groupId) throws Exception {
        JSONArray args = new JSONArray();
        args.put(groupId);

        String payload = buildLnpMessage(502, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return parseLnpResponseCode(responseString);
    }

    public void leaveGroup(String groupId) throws Exception {
        JSONArray args = new JSONArray();
        args.put(groupId);

        String payload = buildLnpMessage(0000, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);
    }

    private JSONObject firstGroupObject() {
        if (data == null || data.length() == 0) {
            return new JSONObject();
        }
        return data.getJSONObject(0);
    }

    public void fetchGroupData(String groupId) throws Exception {
        JSONArray args = new JSONArray();
        args.put(groupId);

        String payload = buildLnpMessage(510, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        this.data =  new JSONArray(parseLnpResponseData(responseString));
    }

    public JSONArray fetchParticipants(String groupId) throws Exception {
        JSONArray members = firstGroupObject().optJSONArray("members");
        return members != null ? members : new JSONArray();
    }

    public JSONArray fetchChannels(String groupId) throws Exception {
        JSONArray channels = firstGroupObject().optJSONArray("channels");
        return channels != null ? channels : new JSONArray();
    }

    //2 functions which will only apply if you are the owner of the group.

    public void createChannel(String groupId, String name, boolean voice) throws Exception {
        JSONArray args = new JSONArray();
        args.put(groupId);
        args.put(name);
        args.put(voice ? "VOICE" : "TEXT");

        String payload = buildLnpMessage(551, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);
        System.out.println("Creating " + (voice ? "voice" : "text") + " channel '" + name + "' in group " + groupId);
    }

    public void kickParticipant(String groupId, String userId) throws Exception {
        JSONArray args = new JSONArray();
        args.put(groupId);
        args.put(userId);

        String payload = buildLnpMessage(552, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);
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
            participants.add(new Friend(o.optString("id"), o.optString("name", "Unknown")));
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