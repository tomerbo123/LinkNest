package co.il.messagehandling;

import co.il.communication.User;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * A single chat message inside a DM.
 *
 * A NOTE: sentBy is the id of the sender, and senderName is his username.
 */
public class Message {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM, HH:mm");

    private final String text;
    private final LocalDateTime sentAt;
    private final String sentBy;
    private final int id;
    private final String senderName;

    public Message(String text, LocalDateTime sentAt, String sentBy, String senderName, int id) {
        this.text = text;
        this.sentAt = sentAt;
        this.sentBy = sentBy;
        this.senderName = senderName;
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public boolean isSentByMe() {
        return Objects.equals(sentBy, User.id);
    }

    public String getSenderName() {
        return senderName;
    }

    public String getFormattedDate() {
        return sentAt.format(DATE_FORMAT);
    }
}