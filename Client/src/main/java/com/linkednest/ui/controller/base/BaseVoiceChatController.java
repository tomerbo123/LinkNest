package com.linkednest.ui.controller.base;

import com.linkednest.model.CallParticipant;
import com.linkednest.service.VoiceService;
import com.linkednest.model.ChatSession;
import com.linkednest.ui.components.ParticipantTileController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import org.json.JSONArray;

import java.io.IOException;
import java.util.List;

/**
 * Base for a voice/video-channel screen: shows who is currently connected
 * (as a grid of video tiles), a Join/Leave control, a Mute toggle, and a
 * camera toggle for your own feed. Mirrors BaseChatController's shape so a
 * call screen for friends (1:1 calls) and for group channels can both
 * extend this the same way BaseChatController is shared between DMs and
 * group text channels.
 *
 * This manages connection/mute/camera STATE and the participant grid
 * only — see VoiceService for where the actual audio/video engine plugs
 * in, and ParticipantTileController.setVideoFrame(...) for where decoded
 * remote frames get displayed once that engine exists.
 *
 * Subclasses must provide their own @FXML initialize() (set chatNameLabel,
 * call updateJoinLeaveButton()/updateMuteButton()/updateCameraButton()/
 * loadParticipants()) and their own handleBackClicked(), since each screen
 * goes back somewhere different.
 *
 * Subclass FXML must declare:
 *   - chatNameLabel, participantCountLabel (Label)
 *   - participantsContainer (FlowPane) — holds one ParticipantTile per
 *     remote participant
 *   - localVideoView (ImageView) + localCameraOffLabel (Label) — your own
 *     self-preview tile, fixed in the layout (not part of the grid)
 *   - joinLeaveButton, muteButton, cameraButton (Button)
 */
public class BaseVoiceChatController extends BaseController {

    @FXML protected Label chatNameLabel;
    @FXML protected Label participantCountLabel;
    @FXML protected FlowPane participantsContainer;
    @FXML protected ImageView localVideoView;
    @FXML protected Label localCameraOffLabel;
    @FXML protected Button joinLeaveButton;
    @FXML protected Button muteButton;
    @FXML protected Button cameraButton;

    protected final VoiceService voiceService = new VoiceService();
    protected boolean connected = false;
    protected boolean muted = false;
    protected boolean cameraOn = false;

    protected void loadParticipants() {
        if (ChatSession.getChatID() == null) {
            renderParticipants(List.of());
            return;
        }
        try {
            JSONArray json = voiceService.fetchParticipants(ChatSession.getChatID());
            renderParticipants(VoiceService.parseParticipants(json));
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to load participants."));
        }
    }

    protected void renderParticipants(List<CallParticipant> participants) {
        if (participantCountLabel != null) {
            participantCountLabel.setText(participants.size() + (participants.size() == 1 ? " person" : " people") + " in call");
        }
        participantsContainer.getChildren().clear();

        if (participants.isEmpty()) {
            Label emptyLabel = new Label("No one else is here yet");
            emptyLabel.getStyleClass().add("page-subtitle");
            participantsContainer.getChildren().add(emptyLabel);
            return;
        }

        for (CallParticipant participant : participants) {
            participantsContainer.getChildren().add(buildParticipantTile(participant));
        }
    }

    protected Node buildParticipantTile(CallParticipant participant) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/linkednest/components/ParticipantTile.fxml"));
            Node tile = loader.load();
            ParticipantTileController controller = loader.getController();
            controller.setParticipant(participant);
            return tile;
        } catch (IOException e) {
            throw new RuntimeException("Failed to load participant tile", e);
        }
    }

    @FXML
    protected void handleJoinLeaveClicked() {
        if (ChatSession.getChatID() == null) {
            return;
        }
        boolean wasConnected = connected;
        try {
            if (connected) {
                voiceService.leaveChannel(ChatSession.getChatID());
                connected = false;
                muted = false;
                cameraOn = false;
                updateMuteButton();
                updateCameraButton();
            } else {
                voiceService.joinChannel(ChatSession.getChatID());
                connected = true;
            }
            updateJoinLeaveButton();
            loadParticipants();
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error",
                    wasConnected ? "Failed to leave the voice channel." : "Failed to join the voice channel."));
        }
    }

    @FXML
    protected void handleMuteClicked() {
        if (!connected) {
            return;
        }
        boolean newMuted = !muted;
        try {
            voiceService.setMuted(ChatSession.getChatID(), newMuted);
            muted = newMuted;
            updateMuteButton();
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to change mute state."));
        }
    }

    @FXML
    protected void handleCameraClicked() {
        if (!connected) {
            return;
        }
        boolean newCameraOn = !cameraOn;
        try {
            voiceService.setCamera(ChatSession.getChatID(), newCameraOn);
            cameraOn = newCameraOn;
            updateCameraButton();
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to change camera state."));
        }
    }

    protected void updateJoinLeaveButton() {
        joinLeaveButton.setText(connected ? "Leave Call" : "Join Call");
        joinLeaveButton.getStyleClass().removeAll("primary-button", "remove-button");
        joinLeaveButton.getStyleClass().add(connected ? "remove-button" : "primary-button");

        muteButton.setDisable(!connected);
        cameraButton.setDisable(!connected);
    }

    protected void updateMuteButton() {
        muteButton.setText(muted ? "Unmute" : "Mute");
    }

    protected void updateCameraButton() {
        cameraButton.setText(cameraOn ? "Turn Camera Off" : "Turn Camera On");
        if (localVideoView != null) {
            localVideoView.setVisible(cameraOn);
        }
        if (localCameraOffLabel != null) {
            localCameraOffLabel.setVisible(!cameraOn);
        }
    }
}