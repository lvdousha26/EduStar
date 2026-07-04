package com.cupk.module.message.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 未读消息数响应体
 *
 * @author edu-star
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UnreadCountResponse {

    /** 未读消息总数 */
    private Integer total;
}
