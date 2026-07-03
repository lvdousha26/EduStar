package com.cupk.module.auth.dto;

import com.cupk.common.annotation.FieldMatch;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 校验要求
 * <p>
 * | 参数名 | 类型 | 是否必填 | 说明 |
 * |---|---|---:|---|
 * | `email` | String | 是 | 邮箱地址，需校验格式 |
 * | `verifyCode` | String | 是 | 6 位数字邮箱验证码 |
 * | `password` | String | 是 | 登录密码，6-16 位 |
 * | `confirmPassword` | String | 是 | 确认密码，必须与密码一致 |
 * | `realName` | String | 是 | 真实姓名，2-20 字符 |
 * | `major` | String | 是 | 专业，下拉选择 |
 *
 * - 邮箱必须唯一，已注册邮箱返回 `10006`；
 * - 验证码必须与发送的一致且未过期（5 分钟有效期），否则返回 `10007`；
 * - 密码与确认密码必须一致；
 * - 密码长度 6-16 位；
 * - 注册成功后默认为学生角色（`STUDENT`），账号状态为启用；
 * - 注册成功后不自动登录，前端跳转登录页。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldMatch(first = "password", second = "confirmPassword", message = "两次密码输入不一致")
public class StudentRegisterRequest {
    @Email
    @NotBlank
    private String email;
    @NotBlank
    @Size(min = 6, max = 6)
    private String verifyCode;
    @Size(min = 6, max = 16)
    private String password;
    @Size(min = 6, max = 16)
    private String confirmPassword;
    @Size(min = 2, max = 20)
    private String realName;
    @NotBlank
    private String major;
}
