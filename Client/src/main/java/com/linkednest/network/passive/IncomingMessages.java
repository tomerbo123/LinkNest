package com.linkednest.network.passive;

import com.linkednest.model.Message;
import javafx.collections.FXCollections;
import javafx.collections.ObservableMap;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import java.util.HashSet;
import java.util.Set;


public final class IncomingMessages {

    private static String activeChatId;
    private static Consumer<List<Message>> activeListener;
    private static final ObservableMap<String, Integer> unread = FXCollections.observableHashMap();
    private static final Set<String> muted = new HashSet<>();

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
            clearActive();
        }
    }

    /** Call from central navigation so leaving a chat any way at all stops live-appending. */
    public static void clearActive() {
        activeChatId = null;
        activeListener = null;
    }

    /**
     * @return true if the messages were shown in the currently open chat,
     *         false if they were counted as unread instead.
     */
    public static boolean deliver(String chatId, List<Message> messages) {
        if (activeListener != null && Objects.equals(activeChatId, chatId)) {
            activeListener.accept(messages);
            return true;
        }
        unread.merge(chatId, messages.size(), Integer::sum);
        return false;
    }

    public static ObservableMap<String, Integer> unreadCounts() {
        return unread;
    }

    public static boolean isMuted(String chatId) {
        return muted.contains(chatId);
    }

    public static void setMuted(String chatId, boolean value) {
        if (value) {
            muted.add(chatId);
        } else {
            muted.remove(chatId);
        }
    }
}