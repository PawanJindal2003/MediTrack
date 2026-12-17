package com.airtribe.meditrack.exception;

public class AppointmentNotFoundException extends MediTrackException {

    public AppointmentNotFoundException(Long appointmentId) {
        super("Appointment not found with id: " + appointmentId);
    }

    public AppointmentNotFoundException(String message) {
        super(message);
    }
}