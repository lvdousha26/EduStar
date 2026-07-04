package com.cupk.module.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoginUserInfoDTO {

    private Integer userId;
    private String username;
    private String realName;
    private String avatarUrl;
    private List<RoleInfoDTO> roles;
    private Integer classId;
    private String className;
}
