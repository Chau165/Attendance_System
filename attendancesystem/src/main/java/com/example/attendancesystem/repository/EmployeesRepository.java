package com.example.attendancesystem.repository;

import com.example.attendancesystem.entity.Employees;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeesRepository extends JpaRepository<Employees, Integer> {

    boolean existsByEmployeeCode(String employeeCode);
}
