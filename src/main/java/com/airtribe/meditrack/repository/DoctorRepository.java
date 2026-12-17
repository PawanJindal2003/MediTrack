package com.airtribe.meditrack.repository;

import com.airtribe.meditrack.entity.Doctor;

import java.util.List;

public interface DoctorRepository {
    Doctor getDoctor(Long doctorId);

    List<Doctor> getDoctors();

    Long upsertDoctor(Doctor doctor);

    void removeDoctor(Long doctorId);
}
