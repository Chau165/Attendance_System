package com.example.attendancesystem.service;

import com.example.attendancesystem.dto.response.RoleResponse;
import com.example.attendancesystem.entity.Roles;
import com.example.attendancesystem.repository.RolesRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class RoleService {

    private final RolesRepository rolesRepository;

    public RoleService(RolesRepository rolesRepository) {
        this.rolesRepository = rolesRepository;
    }

    public List<RoleResponse> getAllRoles() {
        return rolesRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private RoleResponse toResponse(Roles role) {
        return new RoleResponse(role.getRoleId(), role.getRoleName());
    }
}
