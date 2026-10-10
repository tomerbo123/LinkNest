package co.il.communication;

public enum CommunicationConstants {
    ACTION_ALLOWED(400),
    ACTION_NOT_ALLOWED(401);

    public final int code;

    CommunicationConstants(int code) {
        this.code = code;
    }
}
