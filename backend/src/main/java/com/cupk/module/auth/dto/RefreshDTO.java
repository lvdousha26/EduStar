package com.cupk.module.auth.dto;

import lombok.Data;

/**
 * 刷新Token请求体
 *
 * @author edu-star
 * @since 1.0
 */
@Data
public class RefreshDTO {
    private String refreshToken;
}
