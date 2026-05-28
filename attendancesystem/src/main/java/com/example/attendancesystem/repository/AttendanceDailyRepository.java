package com.example.attendancesystem.repository;

import com.example.attendancesystem.entity.AttendanceDaily;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceDailyRepository extends JpaRepository<AttendanceDaily, Long> {

    Optional<AttendanceDaily> findByEmployeesEmployeeIdAndWorkDate(Integer employeeId, Date workDate);

    List<AttendanceDaily> findByEmployeesEmployeeIdAndWorkDateBetween(
            Integer employeeId,
            Date startDate,
            Date endDate
    );
}
