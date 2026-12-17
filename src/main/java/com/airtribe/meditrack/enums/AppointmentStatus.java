package com.airtribe.meditrack.enums;

public enum AppointmentStatus {
    Pending,
    Confirmed,
    Cancelled,
    Completed,
    NoShow;

    /** Active appointments still block the doctor's calendar and prevent removal of doctor/patient. */
    public boolean isActive() {
        return this == Pending || this == Confirmed;
    }

    /** Terminal appointments (cancelled/completed/no-show) free the slot and are read-only. */
    public boolean isTerminal() {
        return !isActive();
    }
}
