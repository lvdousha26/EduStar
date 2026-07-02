package com.cupk.security;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CurrentUserInfo {
    private Long userId;
    private String userName;
    private String realName;
    private List<Long> roleIds;
    private List<String> roleNames;

    public boolean hasRole(Long roleId) {
        return this.roleIds != null && this.roleIds.contains(roleId);
    }

    public boolean hasRole(String roleName) {
        return this.roleNames != null && this.roleNames.contains(roleName);
    }
}
