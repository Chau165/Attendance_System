package com.example.attendancesystem.repository;

import com.example.attendancesystem.entity.EmployeeFaceProfiles;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeFaceProfilesRepository extends JpaRepository<EmployeeFaceProfiles, Long> {

    List<EmployeeFaceProfiles> findByIsActiveTrueAndFaceEmbeddingIsNotNull();
}
