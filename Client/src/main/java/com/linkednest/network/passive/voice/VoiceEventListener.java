package com.linkednest.network.passive.voice;

/**
 * Events from the voice connection. IMPORTANT: these are called on the
 * network thread, NOT the JavaFX thread. The UI side must wrap anything that
 * touches the scene graph in Platform.runLater(...).
 */
public interface VoiceEventListener {

    /** Someone else (identifier) is now in the call. May also fire for people already there when you join. */
    void onParticipantJoined(String id);

    void onParticipantLeft(String id);

    /** A complete picture (JPEG/PNG bytes) from this participant. */
    void onVideoFrame(String id, byte[] imageBytes);

    void onCameraStopped(String id);

    /** The server says this identifier already has a voice connection. The client has shut itself down. */
    void onAlreadyConnected();

    /** The socket died or a device could not be opened. Something the user should see. */
    void onError(String message);
}