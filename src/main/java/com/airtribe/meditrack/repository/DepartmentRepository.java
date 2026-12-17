package com.airtribe.meditrack.repository;

import com.airtribe.meditrack.entity.Department;

import java.util.List;

public interface DepartmentRepository {
    Department getDepartment(Long departmentId);

    List<Department> getDepartments();

    Long upsertDepartment(Department department);

    void removeDepartment(Long departmentId);
}