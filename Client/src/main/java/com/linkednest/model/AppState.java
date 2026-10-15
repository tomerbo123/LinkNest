package com.linkednest.model;

public class AppState {

    private static final AppState instance = new AppState();
    private static ChatSession<?> currentChat;
    private AppState() {

    }

    public static AppState getInstance() {
        return instance;
    }

    public static ChatSession<?> getCurrentChat() {
        return currentChat;
    }

    public static void setCurrentChat(ChatSession<?> currentChat) {
        AppState.currentChat = currentChat;
    }
}
