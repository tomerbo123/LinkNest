package com.linkednest.model.idables;

public abstract class IDiable {
    protected String id;
    protected String name;

    public IDiable(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getID() {
        return id;
    }

    public void setID(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }
}
