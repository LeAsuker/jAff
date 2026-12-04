package org.example;

public class ForumException extends RuntimeException {
    private final int status;
    public ForumException(int status, String message) { super(message); this.status = status; }
    public int status() { return status; }
}
