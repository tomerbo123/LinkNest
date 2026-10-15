package com.linkednest.ui.groups;

import com.linkednest.model.AppState;
import com.linkednest.model.Channel;
import com.linkednest.model.ChannelSession;
import com.linkednest.ui.controller.base.BaseVoiceChatController;
import javafx.fxml.FXML;

public class GroupVoiceChatController extends BaseVoiceChatController {

    @FXML
    private void initialize() {
        Channel channel = ChannelSession.getCurrentChannel();
        chatNameLabel.setText(channel != null ? ("🔊  " + channel.getName()) : "Voice Channel");

        updateJoinLeaveButton();
        updateMuteButton();
        updateCameraButton();
        loadParticipants();
    }

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/groups/GroupView.fxml");
    }
}