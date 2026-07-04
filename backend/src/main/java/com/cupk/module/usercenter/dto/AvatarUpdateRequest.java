package com.cupk.module.usercenter.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 修改头像请求
 *
 * @author edu-star
 * @since 1.0
 */
@Data
public class AvatarUpdateRequest {

    @NotNull(message = "头像文件ID不能为空")
    private Long avatarFileId;
}
