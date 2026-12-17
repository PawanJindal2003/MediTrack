package com.airtribe.meditrack.repository.impls;

import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.repository.PatientRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PatientRepositoryImpl implements PatientRepository {
    private static final PatientRepositoryImpl INSTANCE = new PatientRepositoryImpl();

    private final Map<Long, Patient> patientList = new HashMap<>();
    private long nextId = 1;

    public static PatientRepositoryImpl getInstance() {
        return INSTANCE;
    }

    @Override
    public Patient getPatient(Long patientId) {
        return patientList.get(patientId);
    }

    @Override
    public List<Patient> getPatients() {
        return patientList.values().stream().toList();
    }

    @Override
    public Long upsertPatient(Patient request) {
        if (request.getId() == null) {
            long id = nextId++;
            request.setId(id);
            patientList.put(id, request);
            return id;
        }
        patientList.put(request.getId(), request);
        return request.getId();
    }

    @Override
    public void removePatient(Long patientId) {
        Patient patient = patientList.get(patientId);

        if (patient == null) {
            System.out.println("Patient not found");
            return;
        }

        patientList.remove(patientId);

    }
}

