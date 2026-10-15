package com.linkednest.model;

/**
 * A single friend, as shown in the Friends list.
 */
public class Friend implements IDiable{

    private final String id;
    private final String username;

    public Friend(String id, String username) {
        this.id = id;
        this.username = username;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return username;
    }

    @Override
    public String toString() {
        return username + "   " + id;
    }
}