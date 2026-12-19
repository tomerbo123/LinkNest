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
    public JSONArray fetchFriends() throws Exception {
        JSONObject response = ClientSocket.sendRequest("FETCH_FRIENDS_REQUEST");
        if (isOk(response)) {
            return getResponseData(response).getJSONArray("friends");
        }
        return null;
    }

    /**
     * after clicking the remove friend button we will get here to send the request to remove the friend.
     * @return true if the server accepted the request
     * @throws Exception json exception or an IO exception
     */
    public boolean removeFriend(String friendId) throws Exception {
        JSONObject data = new JSONObject();
        data.put("friend_id", friendId);

        JSONObject response = ClientSocket.sendRequest("REMOVING_FRIEND_REQUEST", data);
        return isOk(response);
    }

    /**
     * fetch the friend requests from the server
     * @return json array of the friend requests.
     * @throws Exception json exception or an IO exception
     */
    public JSONArray fetchFriendRequests() throws Exception {
        JSONObject response = ClientSocket.sendRequest("FETCH_FRIEND_REQUESTS_REQUEST");
        if (isOk(response)) {
            return getResponseData(response).getJSONArray("requests");
        }
        return null;
    }

    /**
     * after clicking the send friend request button we will get here to send the request to add the friend.
     * @return true if the server accepted the request
     * @throws Exception json exception or an IO exception
     */
    public boolean sendFriendRequest(String friendId) throws Exception {
        JSONObject data = new JSONObject();
        data.put("friend_id", friendId);

        JSONObject response = ClientSocket.sendRequest("SENDING_FRIEND_REQUEST_REQUEST", data);
        return isOk(response);
    }

    /**
     * after clicking the accept friend button we will get here to send the request to remove the friend request and add the friend.
     * @return true if the server accepted the request
     * @throws Exception json exception or an IO exception
     */
    public boolean acceptFriendRequest(String requesterId) throws Exception {
        JSONObject data = new JSONObject();
        data.put("friend_id", requesterId);

        JSONObject response = ClientSocket.sendRequest("ACCEPTING_FRIEND_REQUEST", data);
        return isOk(response);
    }

    /**
     * same as before with declining.
     * @return true if the server accepted the request
     * @throws Exception json exception or an IO exception
     */
    public boolean declineFriendRequest(String requesterId) throws Exception {
        JSONObject data = new JSONObject();
        data.put("friend_id", requesterId);

        JSONObject response = ClientSocket.sendRequest("DECLINING_FRIEND_REQUEST", data);
        return isOk(response);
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