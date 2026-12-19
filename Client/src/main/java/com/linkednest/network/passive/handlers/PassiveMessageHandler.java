package com.linkednest.network.passive.handlers;

import org.json.JSONObject;

/**
 * A passive message handler for server push envelopes.
 */
public abstract class PassiveMessageHandler {

    /** The push message type the server puts in the envelope (e.g. "PUSH_TEXT_MESSAGE"). */
    public abstract String type();

    public abstract void handle(JSONObject data) throws Exception;
}