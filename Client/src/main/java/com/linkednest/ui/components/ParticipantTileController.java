package com.linkednest.ui.components;

import com.linkednest.model.idables.CallParticipant;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

public class ParticipantTileController {

    @FXML private ImageView videoView;
    @FXML private Label cameraOffLabel;
    @FXML private Label nameLabel;

    public void setParticipant(CallParticipant participant) {
        nameLabel.setText(participant.getUsername());
        setCameraOn(participant.isCameraOn());
    }

    /** Toggles between showing the video feed and the "camera off" placeholder. */
    public void setCameraOn(boolean cameraOn) {
        videoView.setVisible(cameraOn);
        cameraOffLabel.setVisible(!cameraOn);
    }

    /** Call this with each new decoded frame as your video pipeline delivers them. */
    public void setVideoFrame(Image frame) {
        videoView.setImage(frame);
    }
}