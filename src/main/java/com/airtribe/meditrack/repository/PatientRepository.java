package com.airtribe.meditrack.repository;

import com.airtribe.meditrack.entity.Patient;

import java.util.List;

public interface PatientRepository {
    Patient getPatient(Long patientId);

    List<Patient> getPatients();

    Long upsertPatient(Patient patient);

    void removePatient(Long patientId);
}
