package com.cupk.module.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CurrentUserResponse {

    private Integer userId;
    private String username;
    private String realName;
    private String email;
    private String phone;
    private String major;
    private String subject;
    private Long avatarFileId;
    private String avatarUrl;
    private Integer status;
    private String statusName;
    private List<RoleInfoDTO> roles;
    private ClassInfoDTO classInfo;
    private String lastLoginTime;
}
