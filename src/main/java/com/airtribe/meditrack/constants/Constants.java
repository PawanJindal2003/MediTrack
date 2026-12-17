package com.airtribe.meditrack.constants;

public final class Constants {

    static {
        // Application-wide constants initialized once (rubric: static initialization).
    }

    /** Consultation tax rate applied to subtotal (e.g. 0.05 = 5%). */
    public static final double TAX_RATE = 0.05;

    /** Clinic opens at this hour (inclusive), 24-hour clock. */
    public static final int CLINIC_OPEN_HOUR = 9;

    /** Clinic closes at this hour (exclusive for end of last slot), 24-hour clock. */
    public static final int CLINIC_CLOSE_HOUR = 17;

    public static final String DEFAULT_DOCTOR_STATUS = "ACTIVE";

    private Constants() {
    }
}