package com.cupk.security;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CurrentUserInfo {
    private Integer userId;
    private String userName;
    private String realName;
    private Integer roleId;
    private String roleName;

    public boolean hasRole(Integer roleId) {
        return this.roleId != null && this.roleId.equals(roleId);
    }

    public boolean hasRole(String roleName) {
        return this.roleName != null && this.roleName.equals(roleName);
    }
}
