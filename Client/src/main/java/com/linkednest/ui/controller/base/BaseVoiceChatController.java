package com.linkednest.ui.controller.base;

import com.linkednest.model.ChannelSession;
import com.linkednest.model.User;
import com.linkednest.model.idables.CallParticipant;
import com.linkednest.network.passive.voice.audio.VoiceEventListener;
import com.linkednest.service.VoiceService;
import com.linkednest.ui.components.ParticipantTileController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import org.json.JSONArray;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.*;

public class BaseVoiceChatController extends BaseController implements VoiceEventListener {

    @FXML protected Label chatNameLabel;
    @FXML protected Label participantCountLabel;
    @FXML protected Pane participantsContainer;
    @FXML protected ImageView localVideoView;
    @FXML protected Label localCameraOffLabel;
    @FXML protected Button joinLeaveButton;
    @FXML protected Button muteButton;
    @FXML protected Button cameraButton;

    protected final VoiceService voiceService = new VoiceService();
    protected boolean connected = false;
    protected boolean muted = false;
    protected boolean cameraOn = false;

    protected final Map<String, Image> lastFrames = new HashMap<>();
    protected final Set<String> camerasOn = new HashSet<>();
    protected final Map<String, ParticipantTileController> activeTiles = new HashMap<>();

    protected void loadParticipants() {
        if (ChannelSession.getCurrentChannel() == null || ChannelSession.getCurrentChannel().getID() == null) {
            Platform.runLater(() -> renderParticipants(List.of()));
            return;
        }
        try {
            JSONArray json = voiceService.fetchParticipants(ChannelSession.getCurrentChannel().getID());
            List<CallParticipant> participants = VoiceService.parseParticipants(json);
            Platform.runLater(() -> renderParticipants(participants));
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to load participants."));
        }
    }

    protected void renderParticipants(List<CallParticipant> participants) {
        if (participantCountLabel != null) {
            participantCountLabel.setText(participants.size() + (participants.size() == 1 ? " person" : " people") + " in call");
        }
        participantsContainer.getChildren().clear();
        activeTiles.clear();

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

            String id = participant.getID();
            activeTiles.put(id, controller);

            // Restore camera state and latest frame if this participant is actively streaming
            if (camerasOn.contains(id)) {
                controller.setCameraOn(true);
                Image last = lastFrames.get(id);
                if (last != null) {
                    controller.setVideoFrame(last);
                }
            }

            return tile;
        } catch (IOException e) {
            throw new RuntimeException("Failed to load participant tile", e);
        }
    }

    @FXML
    protected void handleJoinLeaveClicked() {
        if (ChannelSession.getCurrentChannel().getID() == null) {
            return;
        }
        boolean wasConnected = connected;
        try {
            if (connected) {
                voiceService.leaveChannel(ChannelSession.getCurrentChannel().getID());
                connected = false;
                muted = false;
                cameraOn = false;
                camerasOn.clear();
                lastFrames.clear();
                updateMuteButton();
                updateCameraButton();
            } else {
                var connInfo = voiceService.fetchCallConnectionInfo(ChannelSession.getCurrentChannel().getID());
                InetSocketAddress serverAddr = new InetSocketAddress(connInfo.ipAddr(), connInfo.port());
                voiceService.joinChannel(ChannelSession.getCurrentChannel().getID(), serverAddr, connInfo.symmetricKey(), this);
                connected = true;
            }
            updateJoinLeaveButton();
            loadParticipants();
        } catch (Exception e) {
            e.printStackTrace();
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
            voiceService.setMuted(ChannelSession.getCurrentChannel().getID(), newMuted);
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
        if (cameraOn) {
            voiceService.stopCamera();
            cameraOn = false;
            if (User.id != null) {
                camerasOn.remove(User.id);
                lastFrames.remove(User.id);
                ParticipantTileController selfTile = activeTiles.get(User.id);
                if (selfTile != null) {
                    selfTile.setVideoFrame(null);
                    selfTile.setCameraOn(false);
                }
            }
            updateCameraButton();
        } else {
            cameraOn = true;
            updateCameraButton();
            voiceService.startCamera(
                    jpeg -> {
                        Image preview = new Image(new ByteArrayInputStream(jpeg));
                        if (preview.isError()) {
                            return;
                        }
                        Platform.runLater(() -> {
                            if (!cameraOn) {
                                return;
                            }
                            if (localVideoView != null) {
                                localVideoView.setImage(preview);
                            }
                            if (User.id != null) {
                                camerasOn.add(User.id);
                                lastFrames.put(User.id, preview);
                                ParticipantTileController selfTile = activeTiles.get(User.id);
                                if (selfTile != null) {
                                    selfTile.setCameraOn(true);
                                    selfTile.setVideoFrame(preview);
                                }
                            }
                        });
                    },
                    message -> Platform.runLater(() -> {
                        voiceService.stopCamera();
                        cameraOn = false;
                        if (User.id != null) {
                            camerasOn.remove(User.id);
                            lastFrames.remove(User.id);
                            ParticipantTileController selfTile = activeTiles.get(User.id);
                            if (selfTile != null) {
                                selfTile.setVideoFrame(null);
                                selfTile.setCameraOn(false);
                            }
                        }
                        updateCameraButton();
                        showAlert(Alert.AlertType.ERROR, "Camera", message);
                    })
            );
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
        if (!cameraOn && localVideoView != null) {
            localVideoView.setImage(null);
        }
    }

    @Override
    public void onParticipantJoined(String id) {
        Platform.runLater(this::loadParticipants);
    }

    @Override
    public void onParticipantLeft(String id) {
        Platform.runLater(() -> {
            camerasOn.remove(id);
            lastFrames.remove(id);
            loadParticipants();
        });
    }

    @Override
    public void onVideoFrame(String id, byte[] imageBytes) {
        Image image = new Image(new ByteArrayInputStream(imageBytes));
        if (image.isError()) {
            return;
        }
        Platform.runLater(() -> {
            camerasOn.add(id);
            lastFrames.put(id, image);
            ParticipantTileController tile = activeTiles.get(id);
            if (tile != null) {
                tile.setCameraOn(true);
                tile.setVideoFrame(image);
            }
        });
    }

    @Override
    public void onCameraStopped(String id) {
        Platform.runLater(() -> {
            camerasOn.remove(id);
            lastFrames.remove(id);
            ParticipantTileController tile = activeTiles.get(id);
            if (tile != null) {
                tile.setVideoFrame(null);
                tile.setCameraOn(false);
            }
        });
    }

    @Override
    public void onAlreadyConnected() {
        Platform.runLater(() -> {
            dropCall();
            showAlert(Alert.AlertType.WARNING, "Connection Error",
                    "You are already connected to a voice channel from another session.");
        });
    }

    @Override
    public void onError(String message) {
        Platform.runLater(() -> {
            dropCall();
            showAlert(Alert.AlertType.ERROR, "Voice Error", message);
        });
    }

    @Override
    public void onWarning(String message) {
        Platform.runLater(() -> showAlert(Alert.AlertType.WARNING, "Voice", message));
    }

    private void dropCall() {
        voiceService.stopCamera();
        connected = false;
        muted = false;
        cameraOn = false;
        camerasOn.clear();
        lastFrames.clear();
        updateJoinLeaveButton();
        updateMuteButton();
        updateCameraButton();
    }

    protected void cleanup() {
        if (!connected) {
            return;
        }
        try {
            voiceService.leaveChannel(ChannelSession.getCurrentChannel().getID());
        } catch (Exception ignored) {
        }
        connected = false;
        muted = false;
        cameraOn = false;
        camerasOn.clear();
        lastFrames.clear();
    }
}