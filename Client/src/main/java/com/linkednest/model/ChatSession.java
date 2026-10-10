package com.linkednest.model;

/**
 * Chat session for saving the chat data, which group it is or which dm it is.
 */
public final class ChatSession {

    private static String chatID;
    private static Friend currentFriend;
    private static Group currentGroup;

    private ChatSession() {}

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