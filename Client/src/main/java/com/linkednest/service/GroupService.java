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

    private JSONObject groupData;

    public JSONArray fetchGroups() throws Exception {
        JSONObject response = ClientSocket.sendRequest("FETCH_GROUPS_REQUEST");
        if (isOk(response)) {
            return getResponseData(response).getJSONArray("groups");
        }
        return null;
    }

    public boolean createGroup(String name) throws Exception {
        JSONObject data = new JSONObject();
        data.put("name", name);

        JSONObject response = ClientSocket.sendRequest("CREATING_GROUP_REQUEST", data);
        return isOk(response);
    }

    public boolean joinGroup(String groupId) throws Exception {
        JSONObject data = new JSONObject();
        data.put("group_id", groupId);

        JSONObject response = ClientSocket.sendRequest("JOINING_GROUP_REQUEST", data);
        return isOk(response);
    }

    public boolean leaveGroup(String groupId) throws Exception {
        JSONObject data = new JSONObject();
        data.put("group_id", groupId);

        JSONObject response = ClientSocket.sendRequest("EXIT_GROUP_REQUEST", data);
        return isOk(response);
    }

    public void fetchGroupData(String groupId) throws Exception {
        JSONObject data = new JSONObject();
        data.put("group_id", groupId);

        JSONObject response = ClientSocket.sendRequest("GROUP_DATA_REQUEST", data);
        if (isOk(response)) {
            this.groupData = getResponseData(response).optJSONObject("group");
        } else {
            this.groupData = null;
        }
    }

    public JSONArray fetchParticipants(String groupId) throws Exception {
        JSONArray members = groupData != null ? groupData.optJSONArray("members") : null;
        return members != null ? members : new JSONArray();
    }

    public JSONArray fetchChannels(String groupId) throws Exception {
        JSONArray channels = groupData != null ? groupData.optJSONArray("channels") : null;
        return channels != null ? channels : new JSONArray();
    }

    //2 functions which will only apply if you are the owner of the group.

    public boolean createChannel(String groupId, String name, boolean voice) throws Exception {
        JSONObject data = new JSONObject();
        data.put("group_id", groupId);
        data.put("name", name);
        data.put("channel_type", voice ? "VOICE" : "TEXT");

        JSONObject response = ClientSocket.sendRequest("CREATE_CHANNEL_REQUEST", data);
        System.out.println("Creating " + (voice ? "voice" : "text") + " channel '" + name + "' in group " + groupId);
        return isOk(response);
    }

    public boolean kickParticipant(String groupId, String userId) throws Exception {
        JSONObject data = new JSONObject();
        data.put("group_id", groupId);
        data.put("user_id", userId);

        JSONObject response = ClientSocket.sendRequest("KICK_MEMBER_REQUEST", data);
        System.out.println("Kicking " + userId + " from group " + groupId);
        return isOk(response);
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