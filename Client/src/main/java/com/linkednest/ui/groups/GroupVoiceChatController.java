package com.linkednest.ui.groups;

import com.linkednest.model.idables.Channel;
import com.linkednest.model.ChannelSession;
import com.linkednest.ui.controller.base.BaseVoiceChatController;
import javafx.fxml.FXML;
import javafx.scene.Node;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class GroupVoiceChatController extends BaseVoiceChatController {
    protected ScheduledExecutorService participantRefresher;

    @FXML
    private void initialize() {
        Channel channel = ChannelSession.getCurrentChannel();
        chatNameLabel.setText(channel != null ? ("🔊  " + channel.getName()) : "Voice Channel");

        if (localVideoView != null && localVideoView.getParent() != null) {
            Node localYouBox = localVideoView.getParent();
            localYouBox.setVisible(false);
            localYouBox.setManaged(false);
        }

        updateJoinLeaveButton();
        updateMuteButton();
        updateCameraButton();
        loadParticipants();
        startParticipantRefresher();
    }

    protected void startParticipantRefresher() {
        stopParticipantRefresher();
        participantRefresher = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "voice-participants-refresh");
            t.setDaemon(true);
            return t;
        });
        participantRefresher.scheduleAtFixedRate(() -> {
            // Only poll when outside the voice call (inside the call, UDP events update it)
            if (!connected && ChannelSession.getCurrentChannel() != null
                    && ChannelSession.getCurrentChannel().getID() != null) {
                loadParticipants();
            }
        }, 8, 8, TimeUnit.SECONDS);
    }

    public void stopParticipantRefresher() {
        if (participantRefresher != null) {
            participantRefresher.shutdownNow();
            participantRefresher = null;
        }
    }

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/groups/GroupView.fxml");
    }
}