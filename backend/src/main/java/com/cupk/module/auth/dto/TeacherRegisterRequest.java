package com.cupk.module.auth.dto;

import com.cupk.common.annotation.FieldMatch;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldMatch(first = "password", second = "confirmPassword", message = "两次密码输入不一致")
public class TeacherRegisterRequest {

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
    private String subject;
}
