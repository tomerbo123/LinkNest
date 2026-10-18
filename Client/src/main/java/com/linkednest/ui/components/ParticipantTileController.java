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
        nameLabel.setText(participant.getName());
        setCameraOn(participant.isCameraOn());
    }

    public void setCameraOn(boolean cameraOn) {
        videoView.setVisible(cameraOn);
        videoView.setManaged(cameraOn);
        cameraOffLabel.setVisible(!cameraOn);
        cameraOffLabel.setManaged(!cameraOn);
    }

    public void setVideoFrame(Image frame) {
        videoView.setImage(frame);
    }
}