package com.cupk.module.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录响应（Token对）
 *
 * @author edu-star
 * @since 1.0
 */
@Data
@AllArgsConstructor
public class TokenDTO {
    private String accessToken;
    private String refreshToken;
}
