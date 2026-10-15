package com.linkednest.model;

/**
 * A group the user belongs to.
 */
public class Group implements IDiable{

    private final String id;
    private final String name;
    private final String ownerId;

    public Group(String id, String name, String ownerId) {
        this.id = id;
        this.name = name;
        this.ownerId = ownerId;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getOwnerId() {
        return ownerId;
    }
}