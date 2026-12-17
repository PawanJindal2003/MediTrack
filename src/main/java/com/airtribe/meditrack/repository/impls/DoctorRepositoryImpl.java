package com.airtribe.meditrack.repository.impls;

import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.repository.DoctorRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DoctorRepositoryImpl implements DoctorRepository {
    private static final DoctorRepositoryImpl INSTANCE = new DoctorRepositoryImpl();

    private final Map<Long, Doctor> doctorList = new HashMap<>();
    private long nextId = 1;

    public static DoctorRepositoryImpl getInstance() {
        return INSTANCE;
    }

    @Override
    public Doctor getDoctor(Long doctorId) {
        return doctorList.get(doctorId);
    }

    @Override
    public List<Doctor> getDoctors() {
        return doctorList.values().stream().toList();
    }

    @Override
    public Long upsertDoctor(Doctor request) {
        if (request.getId() == null) {
            long id = nextId++;
            request.setId(id);
            doctorList.put(id, request);
            return id;
        }
        doctorList.put(request.getId(), request);
        return request.getId();
    }

    @Override
    public void removeDoctor(Long doctorId) {
        Doctor doctor = doctorList.get(doctorId);

        if(doctor == null) {
            System.out.println("Doctor not found");
            return;
        }

        doctorList.remove(doctorId);
    }
}
