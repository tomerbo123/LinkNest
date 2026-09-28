package co.il.messagehandling;

import co.il.friendshandling.Friend;

/**
 * Tiny shared holder for "which friend's DM are we looking at".
 * FriendsController sets it right before navigating to DMView;
 * DMController reads it when it loads.
 */
public final class ChatSession {

    private static String chatID;
    private static Friend friend;

    private ChatSession() {
    }

    public static Friend getFriend() {
        return friend;
    }

    public static void setFriend(Friend friend) {
        ChatSession.friend = friend;
    }

    public static String getChatID() {
        return chatID;
    }

    public static void setChatID(String chatID) {
        ChatSession.chatID = chatID;
    }
}