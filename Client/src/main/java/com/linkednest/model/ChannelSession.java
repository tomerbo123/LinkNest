package com.linkednest.model;

import com.linkednest.model.idables.Channel;

/*
    a channelSession for every time a user is entering a channel.
 */
public final class ChannelSession {

    private static Channel currentChannel;

    private ChannelSession() {}

    public static void setCurrentChannel(Channel channel) {
        currentChannel = channel;
    }

    public static Channel getCurrentChannel() {
        return currentChannel;
    }
}