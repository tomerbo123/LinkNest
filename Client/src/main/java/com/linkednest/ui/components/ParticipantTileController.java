package com.linkednest.ui.components;

import com.linkednest.model.CallParticipant;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/**
 * Controller for the reusable ParticipantTile.fxml template — one tile per
 * person in a voice/video call's participant grid. Shows their name and,
 * once real video is wired up, their camera feed.
 *
 * This only displays frames it's given; it doesn't capture or decode any
 * video itself. setVideoFrame(...) is the hook for your real video
 * pipeline (WebRTC, your own decoder, whatever you use) — call it with
 * each new decoded frame for this participant as it arrives.
 */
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