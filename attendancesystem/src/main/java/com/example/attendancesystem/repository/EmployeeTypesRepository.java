package com.example.attendancesystem.repository;

import com.example.attendancesystem.entity.EmployeeTypes;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeTypesRepository extends JpaRepository<EmployeeTypes, Integer> {

    Optional<EmployeeTypes> findByTypeNameIgnoreCase(String typeName);
}
