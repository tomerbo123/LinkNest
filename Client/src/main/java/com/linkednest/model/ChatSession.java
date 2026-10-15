package com.linkednest.model;

/**
 * Chat session for saving the chat data, which group it is or which dm it is.
 */
public final class ChatSession<T extends IDiable>{
    private String chatID;
    private T currentInstance;

    //chatId is always being set by setChatID after the request from the server is satisfied.
    public ChatSession(T currentChat) {
        this.currentInstance = currentChat;
    }

    public String getChatID() {
        return chatID;
    }

    public T getCurrentInstance() {
        return currentInstance;
    }

    public void setCurrentChat(T currentChat) {
        this.currentInstance = currentChat;
    }

    public void setChatID(String chatID) {
        this.chatID = chatID;
    }
}