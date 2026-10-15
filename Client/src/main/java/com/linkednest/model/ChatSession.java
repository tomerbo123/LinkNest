package com.linkednest.model;

/**
 * Chat session for saving the chat data, which group it is or which dm it is.
 */
public final class ChatSession<T extends IDiable & IChatable>{
    private T currentInstance;

    public ChatSession(T currentChat) {
        this.currentInstance = currentChat;
    }

    public String getChatID() {
        return currentInstance.getID();
    }

    public T getCurrentInstance() {
        return currentInstance;
    }

    public void setCurrentChat(T currentChat) {
        this.currentInstance = currentChat;
    }

    public void setChatID(String chatID) {
        this.currentInstance.setID(chatID);
    }
}