package com.airtribe.meditrack.observer;

import com.airtribe.meditrack.entity.Appointment;

/** Prints console reminders when appointments are booked or confirmed. */
public class ConsoleReminderObserver implements AppointmentObserver {

    @Override
    public void onAppointmentBooked(Appointment appointment) {
        System.out.println();
        System.out.println("[Reminder] New booking — appointment id "
                + appointment.getId()
                + ", starts "
                + appointment.getSlot().getSlotStartTime()
                + ". Status: Pending (awaiting doctor confirmation).");
    }

    @Override
    public void onAppointmentConfirmed(Appointment appointment) {
        System.out.println();
        System.out.println("[Reminder] Appointment confirmed — id "
                + appointment.getId()
                + " on "
                + appointment.getSlot().getSlotStartTime()
                + ". Patient should arrive 10 minutes early.");
    }
}