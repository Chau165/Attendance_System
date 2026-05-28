package com.example.attendancesystem.repository;

import com.example.attendancesystem.entity.AttendanceLogs;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceLogsRepository extends JpaRepository<AttendanceLogs, Long> {
}
