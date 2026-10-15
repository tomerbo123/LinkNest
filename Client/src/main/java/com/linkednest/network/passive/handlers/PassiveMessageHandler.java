package com.linkednest.network.passive.handlers;

import org.json.JSONArray;

/**
 * A passive ,essage handler to have handling for passive messages.
 */
public abstract class PassiveMessageHandler {

    /** The code the server puts in the passive message (e.g. Constants.C_P_TEXT). */
    public abstract int code();

    public abstract void handle(JSONArray data) throws Exception;
}