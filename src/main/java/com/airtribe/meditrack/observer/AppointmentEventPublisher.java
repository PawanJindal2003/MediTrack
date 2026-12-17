package com.airtribe.meditrack.observer;

import com.airtribe.meditrack.entity.Appointment;

import java.util.ArrayList;
import java.util.List;

public final class AppointmentEventPublisher {

    private static final AppointmentEventPublisher INSTANCE = new AppointmentEventPublisher();

    private final List<AppointmentObserver> observers = new ArrayList<>();

    private AppointmentEventPublisher() {
    }

    public static AppointmentEventPublisher getInstance() {
        return INSTANCE;
    }

    public void register(AppointmentObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void notifyBooked(Appointment appointment) {
        for (AppointmentObserver observer : observers) {
            observer.onAppointmentBooked(appointment);
        }
    }

    public void notifyConfirmed(Appointment appointment) {
        for (AppointmentObserver observer : observers) {
            observer.onAppointmentConfirmed(appointment);
        }
    }
}