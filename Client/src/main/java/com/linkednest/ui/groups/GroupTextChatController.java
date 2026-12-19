package com.linkednest.ui.groups;

import com.linkednest.model.*;
import com.linkednest.model.idables.Channel;
import com.linkednest.ui.controller.base.BaseChatController;
import javafx.fxml.FXML;

public class GroupTextChatController extends BaseChatController {

    @FXML
    private void initialize() {
        Channel channel = ChannelSession.getCurrentChannel();
        if (channel != null) {
            ChatSession<Channel> session = new ChatSession<>(channel);
            session.setChatID(channel.getID());
            currentChatSession = session;
        }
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