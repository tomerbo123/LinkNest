package com.linkednest.service;

import com.linkednest.model.idables.CallParticipant;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything voice/video-channel-related that talks to the backend.
 * Network calls are TODO stubs, same pattern as MessageService/GroupService.
 *
 * IMPORTANT: this only manages connection state and the participant list
 * (including who currently has their camera on). It does not capture,
 * encode, transmit, decode or render any actual audio/video — that's a
 * separate concern (e.g. a WebRTC library, or your own streaming
 * transport) that plugs in wherever joinChannel/leaveChannel/setMuted/
 * setCamera are marked TODO below, and wherever decoded video frames are
 * pushed into a ParticipantTileController via its setVideoFrame(...).
 *
 * Expected participant JSON shape:
 *   { "id": "...", "name": "...", "cameraOn": true | false }
 */
public class VoiceService implements IService {

    public JSONArray fetchParticipants(String channelId) throws Exception {
        // TODO: real call — who is currently connected to this voice channel
        return new JSONArray();
    }

    public void joinChannel(String channelId) throws Exception {
        // TODO: real call to tell the server you're joining, AND start your
        // actual audio engine (capture + connect to whatever transport you use)
        System.out.println("Joining voice channel: " + channelId);
    }

    public void leaveChannel(String channelId) throws Exception {
        // TODO: real call to tell the server you're leaving, AND tear down
        // the audio/video engine connection
        System.out.println("Leaving voice channel: " + channelId);
    }

    public void setMuted(String channelId, boolean muted) throws Exception {
        // TODO: real call (if other participants need to see your mute
        // state), AND actually mute/unmute your local audio capture
        System.out.println((muted ? "Muting" : "Unmuting") + " in voice channel: " + channelId);
    }

    public void setCamera(String channelId, boolean cameraOn) throws Exception {
        // TODO: real call (so other participants know to expect your video
        // feed), AND actually start/stop your local camera capture
        System.out.println((cameraOn ? "Turning camera on" : "Turning camera off") + " in voice channel: " + channelId);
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