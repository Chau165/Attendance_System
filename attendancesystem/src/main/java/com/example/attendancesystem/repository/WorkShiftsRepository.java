package com.example.attendancesystem.repository;

import com.example.attendancesystem.entity.WorkShifts;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkShiftsRepository extends JpaRepository<WorkShifts, Integer> {
}
