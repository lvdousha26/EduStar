package com.cupk.module.auth.dto;

import com.cupk.module.auth.enums.EmailVerifyPurpose;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmailRequest {
    private String email;
    private EmailVerifyPurpose purpose;
}
