package com.linkednest.service;

import com.linkednest.network.ClientSocket;
import com.linkednest.model.Friend;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import static com.linkednest.network.ClientUtils.*;

public class FriendService {

    public JSONArray fetchFriends() throws Exception{
        JSONArray args = new JSONArray();

        String payload = buildLnpMessage(200, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        int statusCode = parseLnpResponseCode(responseString);

        if (statusCode == 400) {
            return new JSONArray(parseLnpResponseData(responseString));
        }
        return null;
    }

    public int removeFriend(String friendId) throws Exception{
        JSONArray args = new JSONArray();
        args.put(friendId);

        String payload = buildLnpMessage(205, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return parseLnpResponseCode(responseString);
    }

    public JSONArray fetchFriendRequests() throws Exception{
        JSONArray args = new JSONArray();

        String payload = buildLnpMessage(201, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        int statusCode = parseLnpResponseCode(responseString);

        if (statusCode == 400) {
            return new JSONArray(parseLnpResponseData(responseString));
        }
        return null;
    }

    public int sendFriendRequest(String friendId) throws Exception{
        JSONArray args = new JSONArray();
        args.put(friendId);

        String payload = buildLnpMessage(202, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return parseLnpResponseCode(responseString);
    }

    public int acceptFriendRequest(String requesterId) throws Exception{
        JSONArray args = new JSONArray();
        args.put(requesterId);

        String payload = buildLnpMessage(203, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return parseLnpResponseCode(responseString);
    }

    public int declineFriendRequest(String requesterId) throws Exception{
        JSONArray args = new JSONArray();
        args.put(requesterId);

        String payload = buildLnpMessage(204, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return parseLnpResponseCode(responseString);
    }

    public static List<Friend> parseFriends(JSONArray json) {
        List<Friend> friends = new ArrayList<>();

        for (int i = 0; i < json.length(); i++) {
            JSONObject jFriend = json.getJSONObject(i);
            String id = jFriend.getString("id");
            String name = jFriend.getString("name");

            Friend friend = new Friend(id, name);
            friends.add(friend);
        }
        return friends;
    }
}