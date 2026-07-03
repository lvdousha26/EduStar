package com.cupk.module.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PermissionsResponse {

    private Integer userId;
    private List<RoleInfoDTO> roles;
    private List<MenuInfoDTO> menus;
    private List<String> buttons;
    private DataScopeDTO dataScope;
}
