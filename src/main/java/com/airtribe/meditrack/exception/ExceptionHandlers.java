package com.airtribe.meditrack.exception;

public final class ExceptionHandlers {

    private ExceptionHandlers() {
    }

    public static String toUserMessage(Throwable throwable) {
        if (throwable == null) {
            return "Unknown error.";
        }
        if (throwable instanceof MediTrackException) {
            return throwable.getMessage();
        }
        if (throwable instanceof IllegalArgumentException) {
            return throwable.getMessage();
        }
        Throwable cause = throwable.getCause();
        if (cause != null && cause != throwable) {
            return toUserMessage(cause);
        }
        return "Unexpected error: " + throwable.getMessage();
    }

    public static void reportToConsole(Throwable throwable) {
        System.out.println("Error: " + toUserMessage(throwable));
    }
}