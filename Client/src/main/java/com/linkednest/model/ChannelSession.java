package com.linkednest.model;

public final class ChannelSession {

    private static Channel currentChannel;

    private ChannelSession() {
    }

    public static void setCurrentChannel(Channel channel) {
        currentChannel = channel;
    }

    public static Channel getCurrentChannel() {
        return currentChannel;
    }
}