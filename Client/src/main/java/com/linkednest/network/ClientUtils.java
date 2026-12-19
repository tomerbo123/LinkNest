package com.linkednest.network;

import org.json.JSONObject;

public class ClientUtils {

    public static final int PROTOCOL_VERSION = 1;
    public static final String STATUS_OK = "OK";

    /**
     * Builds an outgoing JSON envelope.
     * @param type The action name (e.g., "LOGIN_REQUEST")
     * @param reqId The unique request ID (UUID)
     * @param data The JSON object of named arguments (may be null)
     * @return The formatted envelope JSONObject
     */
    public static JSONObject buildEnvelope(String type, String reqId, JSONObject data) {
        JSONObject envelope = new JSONObject();
        envelope.put("version", PROTOCOL_VERSION);
        envelope.put("type", type);
        envelope.put("req_id", reqId);
        envelope.put("data", data != null ? data : new JSONObject());
        return envelope;
    }

    /**
     * Extracts the status string from a server response envelope.
     */
    public static String getResponseStatus(JSONObject response) {
        if (response == null) {
            return "ERROR";
        }
        return response.optString("status", "ERROR");
    }

    /**
     * Returns true if the server response envelope has status "OK".
     */
    public static boolean isOk(JSONObject response) {
        return STATUS_OK.equals(getResponseStatus(response));
    }

    /**
     * Extracts the "data" JSONObject from a server response envelope.
     */
    public static JSONObject getResponseData(JSONObject response) {
        if (response == null || !response.has("data") || response.isNull("data")) {
            return new JSONObject();
        }
        return response.getJSONObject("data");
    }

    /**
     * Extracts the message type from a server envelope (supports both "type" and "msg_type").
     */
    public static String getEnvelopeType(JSONObject envelope) {
        if (envelope == null) {
            return "";
        }
        if (envelope.has("type")) {
            return envelope.optString("type", "");
        }
        return envelope.optString("msg_type", "");
    }
}
