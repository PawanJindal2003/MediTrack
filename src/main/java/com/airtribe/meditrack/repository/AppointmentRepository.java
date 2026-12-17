package com.airtribe.meditrack.repository;

import com.airtribe.meditrack.entity.Appointment;

import java.util.List;

public interface AppointmentRepository {
    void save(Appointment appointment);
    Appointment getById(Long id);
    List<Appointment> findByDoctorId(Long doctorId);
    List<Appointment> findByPatientId(Long patientId);
    void remove(Long id);
}
