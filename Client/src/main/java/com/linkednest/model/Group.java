package com.linkednest.model;

/**
 * A group the user belongs to.
 */
public class Group extends IDiable implements IChatable {

    private final String ownerId;

    public Group(String id, String name, String ownerId) {
        super(id, name);
        this.ownerId = ownerId;
    }

    public String getOwnerId() {
        return ownerId;
    }
}