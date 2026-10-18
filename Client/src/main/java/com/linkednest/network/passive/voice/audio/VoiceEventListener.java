package com.linkednest.network.passive.voice.audio;

public interface VoiceEventListener {

    void onParticipantJoined(String id);

    void onParticipantLeft(String id);

    void onVideoFrame(String id, byte[] imageBytes);

    void onCameraStopped(String id);

    void onAlreadyConnected();

    void onError(String message);

    default void onWarning(String message) {
    }
}