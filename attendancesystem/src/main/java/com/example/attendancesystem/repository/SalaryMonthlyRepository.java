package com.example.attendancesystem.repository;

import com.example.attendancesystem.entity.SalaryMonthly;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalaryMonthlyRepository extends JpaRepository<SalaryMonthly, Long> {

    Optional<SalaryMonthly> findByEmployeesByEmployeeIdEmployeeIdAndSalaryMonthAndSalaryYear(
            Integer employeeId,
            int salaryMonth,
            int salaryYear
    );
}
