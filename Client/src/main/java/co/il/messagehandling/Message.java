package co.il.messagehandling;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * A single chat message inside a DM.
 */
public class Message {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM, HH:mm");

    private final String text;
    private final LocalDateTime sentAt;
    private final boolean sentByMe;
    private final int id;

    public Message(String text, LocalDateTime sentAt, boolean sentByMe, int id) {
        this.text = text;
        this.sentAt = sentAt;
        this.sentByMe = sentByMe;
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
        return sentByMe;
    }

    public String getFormattedDate() {
        return sentAt.format(DATE_FORMAT);
    }
}