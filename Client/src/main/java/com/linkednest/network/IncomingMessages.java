package com.linkednest.network;

import com.linkednest.model.Message;
import javafx.collections.FXCollections;
import javafx.collections.ObservableMap;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Routes messages pushed by the server to whoever should see them.
 *
 * - If the chat the message belongs to is the one currently open, the open
 *   chat's listener gets it (and appends a bubble).
 * - Otherwise the chat's unread count goes up. unreadCounts() is an
 *   ObservableMap so friend/channel rows can bind a badge to it.
 *
 * Everything here must be called on the JavaFX thread (the network
 * handler wraps its call to deliver(...) in Platform.runLater).
 */
public final class IncomingMessages {

    private static String activeChatId;
    private static Consumer<List<Message>> activeListener;
    private static final ObservableMap<String, Integer> unread = FXCollections.observableHashMap();

    private IncomingMessages() {
    }

    /** The chat screen that is now showing registers itself. Opening a chat clears its unread count. */
    public static void setActive(String chatId, Consumer<List<Message>> listener) {
        activeChatId = chatId;
        activeListener = listener;
        unread.remove(chatId);
    }

    /** Only clears if this listener is still the active one, so a late call can't wipe a newer screen. */
    public static void clearActive(Consumer<List<Message>> listener) {
        if (activeListener == listener) {
            activeChatId = null;
            activeListener = null;
        }
    }

    public static void deliver(String chatId, List<Message> messages) {
        if (activeListener != null && Objects.equals(activeChatId, chatId)) {
            activeListener.accept(messages);
        } else {
            unread.merge(chatId, messages.size(), Integer::sum);
        }
    }

    public static ObservableMap<String, Integer> unreadCounts() {
        return unread;
    }

    public static void clearActive() {
        activeChatId = null;
        activeListener = null;
    }
}