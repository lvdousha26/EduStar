package com.cupk.module.auth.dto;

import com.cupk.module.auth.enums.EmailVerifyPurpose;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmailRequest {
    @Email
    @NotBlank
    private String email;
    @NotNull
    private EmailVerifyPurpose purpose;
}
