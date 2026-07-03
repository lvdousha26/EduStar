package com.cupk.module.auth.dto;

import lombok.Data;

/**
 * 登录请求体
 *
 * @author edu-star
 * @since 1.0
 */
@Data
public class LoginDTO {
    private String username;
    private String password;
}
