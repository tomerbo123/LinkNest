package com.linkednest;

import co.il.messagehandling.Message;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Controller for the reusable MessageBubble.fxml template.
 * Call setMessage(...) after loading; it styles the bubble as
 * sent (right, blue) or received (left, light gray).
 */
public class MessageBubbleController {

    @FXML private HBox messageRow;
    @FXML private VBox bubble;
    @FXML private Label messageText;
    @FXML private Label dateLabel;

    public void setMessage(Message message) {
        messageText.setText(message.getText());
        dateLabel.setText(message.getFormattedDate());

        if (message.isSentByMe()) {
            bubble.getStyleClass().add("message-sent");
            messageRow.setAlignment(Pos.CENTER_RIGHT);
        } else {
            bubble.getStyleClass().add("message-received");
            messageRow.setAlignment(Pos.CENTER_LEFT);
        }
    }
}
