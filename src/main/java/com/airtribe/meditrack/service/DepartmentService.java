package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Department;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.repository.DepartmentRepository;
import com.airtribe.meditrack.repository.DoctorRepository;
import com.airtribe.meditrack.util.Validator;

import java.util.List;

public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;

    public DepartmentService(DepartmentRepository departmentRepository, DoctorRepository doctorRepository) {
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
    }

    public Department getDepartment(Long departmentId) {
        return departmentRepository.getDepartment(departmentId);
    }

    public List<Department> getDepartments() {
        return departmentRepository.getDepartments();
    }

    public Long createDepartment(String name, String description) {
        Validator.requireNonBlank(name, "Department name");
        Department department = new Department();
        department.setName(name.trim());
        department.setDescription(blankToNull(description));
        return departmentRepository.upsertDepartment(department);
    }

    public void updateDepartment(Long id, String name, String description) {
        Department department = Validator.requireFound(departmentRepository.getDepartment(id), "Department", id);
        Validator.requireNonBlank(name, "Department name");
        department.setName(name.trim());
        department.setDescription(blankToNull(description));
        departmentRepository.upsertDepartment(department);
    }

    public void removeDepartment(Long departmentId) {
        Validator.requireFound(departmentRepository.getDepartment(departmentId), "Department", departmentId);
        boolean hasDoctors = doctorRepository.getDoctors().stream()
                .anyMatch(doctor -> departmentId.equals(doctor.getDepartmentId()));
        if (hasDoctors) {
            throw new InvalidDataException(
                    "Cannot remove department: one or more doctors are still assigned to it.");
        }
        departmentRepository.removeDepartment(departmentId);
    }

    public void requireDepartment(Long departmentId) {
        Validator.requirePositiveId(departmentId, "department");
        Validator.requireFound(departmentRepository.getDepartment(departmentId), "Department", departmentId);
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}