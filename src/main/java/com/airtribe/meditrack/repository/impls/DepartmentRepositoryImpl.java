package com.airtribe.meditrack.repository.impls;

import com.airtribe.meditrack.entity.Department;
import com.airtribe.meditrack.repository.DepartmentRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DepartmentRepositoryImpl implements DepartmentRepository {
    private static final DepartmentRepositoryImpl INSTANCE = new DepartmentRepositoryImpl();

    private final Map<Long, Department> departments = new HashMap<>();
    private long nextId = 1;

    private DepartmentRepositoryImpl() {
    }

    public static DepartmentRepositoryImpl getInstance() {
        return INSTANCE;
    }

    @Override
    public Department getDepartment(Long departmentId) {
        return departments.get(departmentId);
    }

    @Override
    public List<Department> getDepartments() {
        return departments.values().stream().toList();
    }

    @Override
    public Long upsertDepartment(Department department) {
        if (department.getId() == null) {
            long id = nextId++;
            department.setId(id);
            departments.put(id, department);
            return id;
        }
        departments.put(department.getId(), department);
        return department.getId();
    }

    @Override
    public void removeDepartment(Long departmentId) {
        departments.remove(departmentId);
    }
}