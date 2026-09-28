package com.linkednest;

import co.il.friendshandling.Friend;
import co.il.messagehandling.ChatSession;
import co.il.messagehandling.Message;
import co.il.messagehandling.MessageService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.json.JSONArray;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

public class DMController extends BaseController {

    @FXML private Label chatNameLabel;
    @FXML private ScrollPane messagesScroll;
    @FXML private VBox messagesContainer;
    @FXML private TextField messageField;

    private final MessageService messageService = new MessageService();
    private int currentBeforeID = -1;

    @FXML
    private void initialize() {
        chatNameLabel.setText(ChatSession.getFriend().getUsername());

        messagesContainer.heightProperty().addListener((obs, oldH, newH) -> messagesScroll.setVvalue(1.0));

        try {
            ChatSession.setChatID(messageService.fetchConversationId(ChatSession.getFriend().getId()));
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to initialize chat."));
        }
        loadMessages();
    }

    private void loadMessages() {
        if (ChatSession.getChatID() == null) {
            renderMessages(List.of());
            return;
        }
        try{
            JSONArray messagesJson = messageService.fetchMessages(ChatSession.getChatID(), currentBeforeID);
            List<Message> newMessages = MessageService.parseMessages(messagesJson);

            if (!newMessages.isEmpty()) {
                currentBeforeID = newMessages.get(0).getId();
            }

            renderMessages(newMessages);
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to load messages."));
        }
    }

    private void renderMessages(List<Message> messages) {
        messagesContainer.getChildren().clear();

        if (messages.isEmpty()) {
            Label emptyLabel = new Label("No messages yet — say hi!");
            emptyLabel.getStyleClass().add("page-subtitle");
            messagesContainer.getChildren().add(emptyLabel);
            return;
        }

        for (Message message : messages) {
            messagesContainer.getChildren().add(buildBubble(message));
        }
    }

    private Node buildBubble(Message message) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/linkednest/MessageBubble.fxml"));
            Node bubble = loader.load();
            MessageBubbleController controller = loader.getController();
            controller.setMessage(message);
            return bubble;
        } catch (IOException e) {
            throw new RuntimeException("Failed to load message bubble", e);
        }
    }

    @FXML
    private void handleSendClicked() {
        String text = messageField.getText().trim();
        if (text.isEmpty() || ChatSession.getChatID() == null) {
            return;
        }

        try{
            messageService.sendMessage(ChatSession.getChatID(), text);
            messageField.clear();
            if (messagesContainer.getChildren().size() == 1
                    && messagesContainer.getChildren().get(0) instanceof Label) {
                messagesContainer.getChildren().clear();
            }

            messagesContainer.getChildren().add(buildBubble(new Message(text, LocalDateTime.now(), true, -1)));

        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to send message."));
        }
    }

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/FriendsView.fxml");
    }
}