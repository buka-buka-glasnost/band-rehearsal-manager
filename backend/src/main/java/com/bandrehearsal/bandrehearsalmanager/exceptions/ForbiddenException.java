package com.bandrehearsal.bandrehearsalmanager.exceptions;

/** Thrown when a member tries something only a leader of the group may do (HTTP 403). */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
