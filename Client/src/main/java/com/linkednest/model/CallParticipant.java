package com.linkednest.model;

public class CallParticipant {

    private final String id;
    private final String username;
    private final boolean cameraOn;

    public CallParticipant(String id, String username, boolean cameraOn) {
        this.id = id;
        this.username = username;
        this.cameraOn = cameraOn;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public boolean isCameraOn() {
        return cameraOn;
    }
}
