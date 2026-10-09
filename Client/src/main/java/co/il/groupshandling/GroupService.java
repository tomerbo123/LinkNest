package co.il.groupshandling;

import co.il.friendshandling.Friend;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class GroupService {

    public JSONArray fetchGroups() throws Exception {
        // TODO: real call, e.g. GET groups for the logged-in user
        return new JSONArray();
    }

    public void createGroup(String name) throws Exception {
        // TODO: real call (the server should make the caller the owner)
        System.out.println("Creating group: " + name);
    }

    public void leaveGroup(String groupId) throws Exception {
        // TODO: real call
        System.out.println("Leaving group: " + groupId);
    }

    public void sendJoinRequest(String groupId) throws Exception {
        // TODO: real call
        System.out.println("Sending join request to group: " + groupId);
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