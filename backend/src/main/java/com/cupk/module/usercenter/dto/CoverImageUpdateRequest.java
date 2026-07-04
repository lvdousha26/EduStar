package com.cupk.module.usercenter.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 修改背景图请求
 *
 * @author edu-star
 * @since 1.0
 */
@Data
public class CoverImageUpdateRequest {

    @NotNull(message = "背景图文件ID不能为空")
    private Long coverFileId;
}
