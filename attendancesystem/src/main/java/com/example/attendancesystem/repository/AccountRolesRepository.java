package com.example.attendancesystem.repository;

import com.example.attendancesystem.entity.AccountRoles;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRolesRepository extends JpaRepository<AccountRoles, Long> {

    boolean existsByRolesRoleNameIgnoreCase(String roleName);
}
