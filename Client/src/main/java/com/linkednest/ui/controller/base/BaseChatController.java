package com.linkednest.ui.controller.base;

import com.linkednest.model.*;
import com.linkednest.model.idables.IDiable;
import com.linkednest.network.passive.IncomingMessages;
import com.linkednest.service.MessageService;
import com.linkednest.ui.components.MessageBubbleController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import org.json.JSONArray;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

public class BaseChatController extends BaseController {
    @FXML protected Label chatNameLabel;
    @FXML protected ScrollPane messagesScroll;
    @FXML protected VBox messagesContainer;
    @FXML protected TextField messageField;
    @FXML protected Button muteButton;

    protected final MessageService messageService = new MessageService();
    protected int currentBeforeID = -1;
    protected ChatSession<? extends IDiable> currentChatSession = AppState.getCurrentChat();
    private final Consumer<List<Message>> incomingListener = this :: appendMessages;

    protected void startListening(String chatId) {
        IncomingMessages.setActive(chatId, incomingListener);
    }

    protected void stopListening() {
        IncomingMessages.clearActive(incomingListener);
    }

    private void appendMessages(List<Message> messages) {
        for (Message m : messages) {
            if (m.isSentByMe()) continue;
            if (messagesContainer.getChildren().size() == 1
                    && messagesContainer.getChildren().get(0) instanceof Label) {
                messagesContainer.getChildren().clear();
            }
            messagesContainer.getChildren().add(buildBubble(m));
        }
    }

    protected void loadMessages() {
        if (currentChatSession.getChatID() == null) {
            renderMessages(List.of());
            return;
        }
        try{
            JSONArray messagesJson = messageService.fetchMessages(currentChatSession.getChatID(), currentBeforeID);
            List<Message> newMessages = MessageService.parseMessages(messagesJson);

            if (!newMessages.isEmpty()) {
                currentBeforeID = newMessages.get(0).getId();
            }

            renderMessages(newMessages);
            startListening(currentChatSession.getChatID());
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to load messages."));
        }
    }

    protected void renderMessages(List<Message> messages) {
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

    protected Node buildBubble(Message message) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/linkednest/components/MessageBubble.fxml"));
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
        if (text.isEmpty() || currentChatSession.getChatID() == null) {
            return;
        }

        try{
            messageService.sendMessage(currentChatSession.getChatID(), text);
            messageField.clear();
            if (messagesContainer.getChildren().size() == 1
                    && messagesContainer.getChildren().get(0) instanceof Label) {
                messagesContainer.getChildren().clear();
            }

            messagesContainer.getChildren().add(buildBubble(new Message(text, LocalDateTime.now(), User.id, User.username, -1)));

        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to send message."));
        }
    }

    protected void refreshMuteState() {
        String id = currentChatSession.getChatID();
        if (id == null) { muteButton.setDisable(true); return; }
        try {
            IncomingMessages.setMuted(id, messageService.fetchMuted(id)); // your call: action -> handle_get_muted
        } catch (Exception ignored) { }
        updateMuteButton();
    }

    protected void updateMuteButton() {
        boolean muted = IncomingMessages.isMuted(currentChatSession.getChatID());
        muteButton.setText(muted ? "🔕" : "🔔");
    }

    @FXML
    protected void handleMuteClicked() {
        String id = currentChatSession.getChatID();
        boolean newState = !IncomingMessages.isMuted(id);
        try {
            messageService.setMuted(id, newState);       // your call: action -> handle_set_muted, args [id, newState]
            IncomingMessages.setMuted(id, newState);
            updateMuteButton();
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to change mute."));
        }
    }
}
