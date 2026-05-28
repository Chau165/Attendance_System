package com.example.attendancesystem.dto.response;

public class RoleResponse {

    private final Integer roleId;
    private final String roleName;

    public RoleResponse(Integer roleId, String roleName) {
        this.roleId = roleId;
        this.roleName = roleName;
    }

    public Integer getRoleId() {
        return roleId;
    }

    public String getRoleName() {
        return roleName;
    }
}
