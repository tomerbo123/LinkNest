package com.linkednest.service;

import com.linkednest.model.User;
import com.linkednest.model.idables.CallParticipant;
import com.linkednest.network.ClientSocket;
import com.linkednest.network.passive.voice.VoiceCipher;
import com.linkednest.network.passive.voice.VoiceClient;
import com.linkednest.network.passive.voice.VoiceEventListener;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;

import static com.linkednest.network.ClientUtils.*;

public class VoiceService implements IService {

    private VoiceClient voiceClient;
    public record CallConnectionInfo(String ipAddr, int port, String callId, byte[] symmetricKey) {}

    public CallConnectionInfo fetchCallConnectionInfo(String channelId) throws Exception {
        JSONArray args = new JSONArray();
        args.put(channelId);

        String payload = buildLnpMessage(650, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        JSONArray response = new JSONArray(parseLnpResponseData(responseString));

        String ipAddr = response.getString(0);
        int port = response.getInt(1);
        String callId = response.getString(2);
        byte[] key = java.util.Base64.getDecoder().decode(response.getString(3));
        return new CallConnectionInfo(ipAddr, port, callId, key);
    }

    public JSONArray fetchParticipants(String channelId) throws Exception {
        JSONArray args = new JSONArray();
        args.put(channelId);

        String payload = buildLnpMessage(651, args);
        byte[] requestBytes = ClientSocket.encode(payload);

        String responseString = ClientSocket.sendReceive(requestBytes);

        return new JSONArray(parseLnpResponseData(responseString));
    }

    public void joinChannel(String channelId, InetSocketAddress serverAddress, byte[] symmetricKey, VoiceEventListener listener) throws Exception {
        if (voiceClient != null) {
            voiceClient.disconnect();
        }

        VoiceCipher cipher = new VoiceCipher.AesGcm(symmetricKey);
        voiceClient = new VoiceClient(User.id, cipher, listener);

        voiceClient.connect(serverAddress);
    }

    public void leaveChannel(String channelId) throws Exception {
        if (voiceClient != null) {
            voiceClient.disconnect();
            voiceClient = null;
        }
    }

    public void setMuted(String channelId, boolean muted) throws Exception {
        if (voiceClient != null) {
            voiceClient.setMuted(muted);
        }
    }

    public void setCamera(String channelId, boolean cameraOn) throws Exception {
        if (voiceClient != null) {
            if (!cameraOn) {
                voiceClient.sendStoppedCamera();
            } else {
                // TODO: Hook up webcam capture loop here.
                // When you have a frame, call: voiceClient.sendImage(jpegBytes);
            }
        }
    }

    public static List<CallParticipant> parseParticipants(JSONArray json) {
        List<CallParticipant> participants = new ArrayList<>();
        for (int i = 0; i < json.length(); i++) {
            JSONObject o = json.getJSONObject(i);
            // Accept either "name" or "username" for the display name, since
            // different endpoints in this project have used both keys.
            String name = o.has("name") ? o.optString("name", "Unknown") : o.optString("username", "Unknown");
            boolean cameraOn = o.optBoolean("cameraOn", false);
            participants.add(new CallParticipant(o.optString("id"), name, cameraOn));
        }
        return participants;
    }
}