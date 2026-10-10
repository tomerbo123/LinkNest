package com.linkednest.groups;

import co.il.channels.Channel;
import co.il.channels.ChannelSession;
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