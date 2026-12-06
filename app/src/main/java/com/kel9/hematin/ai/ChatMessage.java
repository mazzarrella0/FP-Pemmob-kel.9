package com.kel9.hematin.ai;

public class ChatMessage {

    public static final int ROLE_USER = 0;
    public static final int ROLE_ASSISTANT = 1;

    public final int role;
    public final String message;
    public final String sourceBadge;
    public final long timestamp;

    public ChatMessage(int role, String message, String sourceBadge, long timestamp) {
        this.role = role;
        this.message = message;
        this.sourceBadge = sourceBadge;
        this.timestamp = timestamp;
    }
}
