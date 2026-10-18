package com.linkednest.service;

import com.linkednest.model.User;
import com.linkednest.model.idables.CallParticipant;
import com.linkednest.network.ClientSocket;
import com.linkednest.network.passive.voice.VoiceClient;
import com.linkednest.network.passive.voice.audio.VoiceCipher;
import com.linkednest.network.passive.voice.audio.VoiceEventListener;
import com.linkednest.network.passive.voice.video.CameraStreamer;
import com.linkednest.network.passive.voice.video.WebcamCameraSource;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.linkednest.network.ClientUtils.*;

public class VoiceService implements IService {

    private VoiceClient voiceClient;
    private CameraStreamer cameraStreamer;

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
        stopCamera();
        if (voiceClient != null) {
            voiceClient.disconnect();
        }
        WebcamCameraSource.preloadAsync();
        VoiceCipher cipher = new VoiceCipher.AesGcm(symmetricKey);
        voiceClient = new VoiceClient(User.id, cipher, listener);
        voiceClient.connect(serverAddress);
    }

    public void leaveChannel(String channelId) throws Exception {
        stopCamera();
        if (voiceClient != null) {
            voiceClient.disconnect();
            voiceClient = null;
        }
    }

    public void setMuted(String channelId, boolean muted) {
        if (voiceClient != null) {
            voiceClient.setMuted(muted);
        }
    }

    public void startCamera(Consumer<byte[]> onLocalFrame, Consumer<String> onError) {
        if (voiceClient == null || cameraStreamer != null) {
            return;
        }
        VoiceClient client = voiceClient;
        cameraStreamer = new CameraStreamer(
                new WebcamCameraSource(),
                10,
                320,
                0.5f,
                jpeg -> {
                    onLocalFrame.accept(jpeg);
                    client.sendImage(jpeg);
                },
                onError
        );
        cameraStreamer.start();
    }

    public void stopCamera() {
        if (cameraStreamer == null) {
            return;
        }
        cameraStreamer.stop();
        cameraStreamer = null;
        if (voiceClient != null) {
            voiceClient.sendStoppedCamera();
        }
    }

    public static List<CallParticipant> parseParticipants(JSONArray json) {
        List<CallParticipant> participants = new ArrayList<>();
        for (int i = 0; i < json.length(); i++) {
            JSONObject o = json.getJSONObject(i);
            String name = o.has("name") ? o.optString("name", "Unknown") : o.optString("username", "Unknown");
            boolean cameraOn = o.optBoolean("cameraOn", false);
            participants.add(new CallParticipant(o.optString("id"), name, cameraOn));
        }
        return participants;
    }
}