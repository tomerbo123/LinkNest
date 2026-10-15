package com.linkednest.ui.friends;

import com.linkednest.model.ChatSession;
import com.linkednest.ui.controller.base.BaseChatController;
import javafx.application.Platform;
import javafx.fxml.FXML;

import javafx.scene.control.Alert;

public class DMController extends BaseChatController {

    @FXML
    private void initialize() {
        chatNameLabel.setText(currentChatSession.getCurrentInstance().getName());

        messagesContainer.heightProperty().addListener((obs, oldH, newH) -> messagesScroll.setVvalue(1.0));

        try {
            currentChatSession.setChatID(messageService.fetchConversationId(currentChatSession.getCurrentInstance().getID()));
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to initialize chat."));
        }
        loadMessages();
    }

    @FXML
    private void handleBackClicked() {
        stopListening();
        navigateTo("/com/linkednest/friends/FriendsView.fxml");
    }
}