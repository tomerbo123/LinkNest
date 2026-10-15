package com.linkednest.ui.groups;

import com.linkednest.model.*;
import com.linkednest.model.idables.Channel;
import com.linkednest.ui.controller.base.BaseChatController;
import javafx.fxml.FXML;

public class GroupTextChatController extends BaseChatController {

    @FXML
    private void initialize() {
        Channel channel = ChannelSession.getCurrentChannel();
        chatNameLabel.setText(channel != null ? ("#  " + channel.getName()) : "Text Channel");

        // Keep the newest message in view as the list grows.
        messagesContainer.heightProperty().addListener((obs, oldH, newH) -> messagesScroll.setVvalue(1.0));

        loadMessages();
    }

    @FXML
    private void handleBackClicked() {
        stopListening();
        navigateTo("/com/linkednest/groups/GroupView.fxml");
    }
}