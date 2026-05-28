package com.example.attendancesystem.service;

import com.example.attendancesystem.dto.response.DepartmentResponse;
import com.example.attendancesystem.entity.Departments;
import com.example.attendancesystem.repository.DepartmentsRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DepartmentService {

    private final DepartmentsRepository departmentsRepository;

    public DepartmentService(DepartmentsRepository departmentsRepository) {
        this.departmentsRepository = departmentsRepository;
    }

    public List<DepartmentResponse> getAllDepartments() {
        return departmentsRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private DepartmentResponse toResponse(Departments department) {
        Integer managerEmployeeId = department.getEmployees() == null
                ? null
                : department.getEmployees().getEmployeeId();
        return new DepartmentResponse(
                department.getDepartmentId(),
                department.getDepartmentName(),
                department.getDescription(),
                managerEmployeeId,
                department.getCreatedAt()
        );
    }
}
