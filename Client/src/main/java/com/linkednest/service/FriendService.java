package com.linkednest.service;

import com.linkednest.network.ClientSocket;
import com.linkednest.model.idables.Friend;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import static com.linkednest.network.ClientUtils.*;

/**
 * Friend service will handle the communication against the server in all areas including a friend.
 */
public class FriendService implements IService{

    /**
     * fetch the friends list.
     * @return the json array of the friends
     * @throws Exception json exception or an IO exception
     */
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

    /**
     * after clicking the remove friend button we will get here to send the request to remove the friend.
     * @return the code the server sent back
     * @throws Exception json exception or an IO exception
     */
    public int removeFriend(String friendId) throws Exception{
        JSONArray args = new JSONArray();
        args.put(friendId);

        String payload = buildLnpMessage(205, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return parseLnpResponseCode(responseString);
    }

    /**
     * fetch the friend requests from the server
     * @return json array of the friend requests.
     * @throws Exception json exception or an IO exception
     */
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

    /**
     * after clicking the send friend request button we will get here to send the request to add the friend.
     * @return the code the server sent back
     * @throws Exception json exception or an IO exception
     */
    public int sendFriendRequest(String friendId) throws Exception{
        JSONArray args = new JSONArray();
        args.put(friendId);

        String payload = buildLnpMessage(202, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return parseLnpResponseCode(responseString);
    }

    /**
     * after clicking the accept friend button we will get here to send the request to remove the friend request and add the friend.
     * @return the code the server sent back
     * @throws Exception json exception or an IO exception
     */
    public int acceptFriendRequest(String requesterId) throws Exception{
        JSONArray args = new JSONArray();
        args.put(requesterId);

        String payload = buildLnpMessage(203, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return parseLnpResponseCode(responseString);
    }

    /**
     * same as before with declining.
     * @return the code the server sent back
     * @throws Exception json exception or an IO exception
     */
    public int declineFriendRequest(String requesterId) throws Exception{
        JSONArray args = new JSONArray();
        args.put(requesterId);

        String payload = buildLnpMessage(204, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return parseLnpResponseCode(responseString);
    }

    /**
     * parse the json list into friends and saving them in a list of friends
     * @param json - the json data of all the friends (probably given by the server).
     * @return the list of friends.
     */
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