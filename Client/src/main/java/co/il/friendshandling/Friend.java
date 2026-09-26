package co.il.friendshandling;

/**
 * A single friend, as shown in the Friends list.
 */
public class Friend {

    private final String id;
    private final String username;

    public Friend(String id, String username) {
        this.id = id;
        this.username = username;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    @Override
    public String toString() {
        return username + "   " + id;
    }
}