package co.il.communication;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

import static co.il.communication.ClientUtils.*;

//TODO: everything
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

    public static List<Friend> parseFriends(JSONArray json) {
        List<Friend> friends = new ArrayList<>();
        return friends;
    }
}