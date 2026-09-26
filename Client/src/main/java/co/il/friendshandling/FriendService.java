package co.il.friendshandling;

import co.il.communication.ClientSocket;
import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

import static co.il.communication.ClientUtils.*;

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

    public void removeFriend(String friendId) {
        System.out.println("Removing friend: " + friendId);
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

    public void acceptFriendRequest(String requesterId) {
        // TODO: replace with a real call, e.g. POST /api/friend-requests/{requesterId}/accept
        System.out.println("Accepting friend request from: " + requesterId);
    }

    public void declineFriendRequest(String requesterId) {
        // TODO: replace with a real call, e.g. POST /api/friend-requests/{requesterId}/decline
        System.out.println("Declining friend request from: " + requesterId);
    }

    public static List<Friend> parseFriends(JSONArray json) {
        List<Friend> friends = new ArrayList<>();

        for (int i = 0; i < json.length(); i++) {
            String data = json.get(i).toString();
            String[] dataArray = data.split(" ");
            friends.add(new Friend(dataArray[1], dataArray[0]));
        }
        return friends;
    }
}