package com.linkednest.model.idables;

/*
    A simple Channel object to save needed data.
 */
public class Channel extends IDiable implements IChatable{

    private final boolean voice;

    public Channel(String id, String name, boolean voice) {
        super(id, name);
        this.voice = voice;
    }

    public boolean isVoice() {
        return voice;
    }
}