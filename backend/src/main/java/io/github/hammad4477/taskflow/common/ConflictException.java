package io.github.hammad4477.taskflow.common;

/** Thrown when a request is valid but clashes with the current state (HTTP 409). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
