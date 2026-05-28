package com.example.attendancesystem.repository;

import com.example.attendancesystem.entity.Roles;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolesRepository extends JpaRepository<Roles, Integer> {

    Optional<Roles> findByRoleNameIgnoreCase(String roleName);
}
