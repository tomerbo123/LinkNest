package co.il.messagehandling;

import co.il.friendshandling.Friend;

/**
 * Tiny shared holder for "which friend's DM are we looking at".
 * FriendsController sets it right before navigating to DMView;
 * DMController reads it when it loads.
 */
public final class ChatSession {

    private static Friend currentFriend;

    private ChatSession() {
    }

    public static void setCurrentFriend(Friend friend) {
        currentFriend = friend;
    }

    public static Friend getCurrentFriend() {
        return currentFriend;
    }
}