package co.il.groupshandling;

public class Channel {

    private final String id;
    private final String name;
    private final boolean voice;

    public Channel(String id, String name, boolean voice) {
        this.id = id;
        this.name = name;
        this.voice = voice;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isVoice() {
        return voice;
    }
}