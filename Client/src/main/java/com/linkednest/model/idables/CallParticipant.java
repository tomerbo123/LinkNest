package com.linkednest.model.idables;

/*
   A call participant object, a simple one to save the participant and his values.
*/
public class CallParticipant extends IDiable{

    private final boolean cameraOn;

    public CallParticipant(String id, String username, boolean cameraOn) {
        super(id, username);
        this.cameraOn = cameraOn;
    }

    public boolean isCameraOn() {
        return cameraOn;
    }
}
