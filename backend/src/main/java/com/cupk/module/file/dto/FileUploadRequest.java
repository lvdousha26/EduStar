package com.cupk.module.file.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class FileUploadRequest {
    @NotNull
    private MultipartFile file;

    @NotBlank
    private String businessType;

    private String businessId;
}
