package com.linkednest.model.idables;

/**
 * A single friend, as shown in the Friends list.
 */
public class Friend extends IDiable implements IChatable {

    public Friend(String id, String username) {
        super(id, username);
    }

    @Override
    public String toString() {
        return name + "   " + id;
    }
}