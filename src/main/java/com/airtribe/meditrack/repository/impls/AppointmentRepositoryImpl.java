package com.airtribe.meditrack.repository.impls;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.repository.AppointmentRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class AppointmentRepositoryImpl implements AppointmentRepository {
    private static final AppointmentRepositoryImpl INSTANCE = new AppointmentRepositoryImpl();

    private final Map<Long, Appointment> appointments = new HashMap<>();

    private AppointmentRepositoryImpl() {
    }

    public static AppointmentRepositoryImpl getInstance() {
        return INSTANCE;
    }

    @Override
    public void save(Appointment appointment) {
        if (appointment.getId() == null) {
            throw new IllegalArgumentException("Appointment id is required before save.");
        }
        appointments.put(appointment.getId(), appointment);
    }

    @Override
    public Appointment getById(Long id) {
        return appointments.get(id);
    }

    @Override
    public List<Appointment> findByDoctorId(Long doctorId) {
        return appointments.values().stream()
                .filter(appointment -> Objects.equals(doctorId, appointment.getDoctorId()))
                .toList();
    }

    @Override
    public List<Appointment> findByPatientId(Long patientId) {
        return appointments.values().stream()
                .filter(appointment -> Objects.equals(patientId, appointment.getPatientId()))
                .toList();
    }

    @Override
    public void remove(Long id) {
        appointments.remove(id);
    }

    public List<Appointment> findAll() {
        return appointments.values().stream().toList();
    }
}