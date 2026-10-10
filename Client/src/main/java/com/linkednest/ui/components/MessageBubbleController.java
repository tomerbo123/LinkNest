package com.linkednest;

import co.il.communication.User;
import co.il.messagehandling.Message;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.Objects;

public class MessageBubbleController {

    @FXML private HBox messageRow;
    @FXML private VBox bubble;
    @FXML private Label senderNameLabel;
    @FXML private Label messageText;
    @FXML private Label dateLabel;

    public void setMessage(Message message) {
        senderNameLabel.setText(message.getSenderName());
        messageText.setText(message.getText());
        dateLabel.setText(message.getFormattedDate());

        boolean sentByMe = message.isSentByMe();

        if (sentByMe) {
            bubble.getStyleClass().add("message-sent");
            messageRow.setAlignment(Pos.CENTER_RIGHT);
        } else {
            bubble.getStyleClass().add("message-received");
            messageRow.setAlignment(Pos.CENTER_LEFT);
        }
    }
}