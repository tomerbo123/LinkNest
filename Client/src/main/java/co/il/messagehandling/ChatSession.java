package co.il.messagehandling;

import co.il.friendshandling.Friend;
import co.il.groupshandling.Group;

/**
 * Tiny shared holder for "which friend's DM are we looking at".
 * FriendsController sets it right before navigating to DMView;
 * DMController reads it when it loads.
 */
public final class ChatSession {

    private static String chatID;
    private static Friend currentFriend;
    private static Group currentGroup;

    private ChatSession() {
    }

    public static Friend getFriend() {
        return currentFriend;
    }

    public static void setFriend(Friend friend) {
        ChatSession.currentFriend = friend;
    }

    public static String getChatID() {
        return chatID;
    }

    public static void setChatID(String chatID) {
        ChatSession.chatID = chatID;
    }

    public static void setCurrentGroup(Group group) {
        ChatSession.currentGroup = group;
    }

    public static Group getCurrentGroup() {
        return currentGroup;
    }
}