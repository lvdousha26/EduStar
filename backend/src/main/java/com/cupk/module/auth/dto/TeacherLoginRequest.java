package com.cupk.module.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TeacherLoginRequest {

    @NotBlank
    private String account;

    @NotBlank
    private String password;

    @NotBlank
    private String captchaKey;

    @NotBlank
    private String captchaCode;
}
