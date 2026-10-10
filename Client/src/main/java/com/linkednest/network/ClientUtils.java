package co.il.communication;

import org.json.JSONArray;
import org.json.JSONObject;

public class ClientUtils {
    /**
     * Builds an outgoing LNP message.
     * @param code The action code (e.g., 100 for Login)
     * @param data The JSON array of arguments
     * @return The formatted string to be sent
     */
    public static String buildLnpMessage(int code, JSONArray data) {
        return "LNP\n" + code + "\n" + data.toString();
    }

    /**
     * Parses an incoming LNP message.
     * @param rawMessage The decrypted string received from the server
     * @return The status code, or -1 if the protocol is invalid
     */
    public static int parseLnpResponseCode(String rawMessage) {
        if (rawMessage == null) {
            return -1;
        }
        try {
            String[] parts = rawMessage.split("\n", 3);
            if (parts.length >= 3 && parts[0].equals("LNP")) {
                return Integer.parseInt(parts[1]);
            }
        } catch (Exception e) {
            System.err.println("Failed to parse LNP message: " + e.getMessage());
        }
        return -1; // Indicates a protocol error
    }

    /**
     * Parses an incoming LNP message.
     * @param rawMessage The decrypted string received from the server
     * @return The JsonObject of the data
     */
    public static String parseLnpResponseData(String rawMessage) {
        if (rawMessage == null) {
            return "";
        }
        try {
            String[] parts = rawMessage.split("\n", 3);
            if (parts.length >= 3 && parts[0].equals("LNP")) {
                return parts[2];
            }
        } catch (Exception e) {
            System.err.println("Failed to parse LNP message: " + e.getMessage());
        }
        return ""; // Indicates a protocol error
    }
}
