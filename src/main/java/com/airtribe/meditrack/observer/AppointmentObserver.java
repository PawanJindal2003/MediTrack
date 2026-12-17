package com.airtribe.meditrack.observer;

import com.airtribe.meditrack.entity.Appointment;

/** Observer for appointment lifecycle notifications (console reminders). */
public interface AppointmentObserver {

    void onAppointmentBooked(Appointment appointment);

    void onAppointmentConfirmed(Appointment appointment);
}