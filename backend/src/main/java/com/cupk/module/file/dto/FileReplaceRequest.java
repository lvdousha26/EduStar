package com.cupk.module.file.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class FileReplaceRequest {

    @NotNull
    private MultipartFile file;
}