package com.airtribe.meditrack.exception;

public class InvalidDataException extends MediTrackException {

    public InvalidDataException(String message) {
        super(message);
    }

    public InvalidDataException(String message, Throwable cause) {
        super(message, cause);
    }
}