package com.cupk.module.banner.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class BannerUpdateRequest {
    @NotBlank
    private String title;
    private String subtitle;
    private String buttonText;
    private String buttonLink;
    private String imageUrl;
    private String bgColor;
    private Integer sortOrder;
    private Boolean isActive;
}
