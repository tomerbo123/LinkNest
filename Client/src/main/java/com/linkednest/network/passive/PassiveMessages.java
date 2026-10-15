package com.linkednest.network.passive;

import com.linkednest.network.passive.handlers.PassiveMessageHandler;
import javafx.application.Platform;
import org.json.JSONArray;

import java.util.HashMap;
import java.util.Map;

/**
 * Entry point for every server push. Your socket listener calls
 * PassiveMessages.dispatch(code, data) whenever it sees a passive message;
 * this finds the registered handler and runs it on the JavaFX thread.
 *
 * Register handlers once at startup:
 *     PassiveMessages.register(new TextMessageHandler());
 */
public final class PassiveMessages {

    private static final Map<Integer, PassiveMessageHandler> handlers = new HashMap<>();

    private PassiveMessages() {
    }

    public static void register(PassiveMessageHandler handler) {
        handlers.put(handler.code(), handler);
    }

    public static void dispatch(int code, JSONArray data) {
        PassiveMessageHandler handler = handlers.get(code);
        if (handler == null) {
            System.out.println("[PUSH] no handler registered for code " + code);
            return;
        }
        Platform.runLater(() -> {
            try {
                handler.handle(data);
            } catch (Exception e) {
                // one bad push must never take down the listener
                e.printStackTrace();
            }
        });
    }
}
