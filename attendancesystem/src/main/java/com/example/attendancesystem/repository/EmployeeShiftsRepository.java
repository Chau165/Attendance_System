package com.example.attendancesystem.repository;

import com.example.attendancesystem.entity.EmployeeShifts;
import java.util.Date;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeShiftsRepository extends JpaRepository<EmployeeShifts, Integer> {

    boolean existsByEmployeesEmployeeIdAndWorkDate(Integer employeeId, Date workDate);

    Optional<EmployeeShifts> findByEmployeesEmployeeIdAndWorkDate(Integer employeeId, Date workDate);

    Optional<EmployeeShifts> findTopByEmployeesEmployeeIdAndWorkDateLessThanEqualOrderByWorkDateDesc(
            Integer employeeId, Date workDate);
}
