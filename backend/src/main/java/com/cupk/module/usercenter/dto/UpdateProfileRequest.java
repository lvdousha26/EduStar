package com.cupk.module.usercenter.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改个人资料请求
 *
 * @author edu-star
 * @since 1.0
 */
@Data
public class UpdateProfileRequest {

    @NotBlank(message = "姓名不能为空")
    @Size(min = 2, max = 20, message = "姓名长度为2-20个字符")
    private String realName;

    private String phone;

    private String major;

    @Size(max = 100, message = "个性签名最多100个字符")
    private String signature;
}
