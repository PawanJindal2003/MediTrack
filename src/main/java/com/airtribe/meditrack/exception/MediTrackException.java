package com.airtribe.meditrack.exception;

public abstract class MediTrackException extends RuntimeException {

    protected MediTrackException(String message) {
        super(message);
    }

    protected MediTrackException(String message, Throwable cause) {
        super(message, cause);
    }
}