package com.cupk.module.banner.controller;

import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.common.infrastructure.Result;
import com.cupk.module.banner.dto.BannerCreateRequest;
import com.cupk.module.banner.dto.BannerUpdateRequest;
import com.cupk.module.banner.entity.Banner;
import com.cupk.module.banner.service.BannerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BannerController {

    private final BannerService bannerService;

    @Value("${file.upload-path:uploads}")
    private String uploadPath;

    private File getUploadDir() {
        File dir = new File(uploadPath);
        if (!dir.isAbsolute()) {
            dir = new File(System.getProperty("user.dir"), uploadPath);
        }
        return dir;
    }

    // ==================== 公开接口 ====================

    @GetMapping("/banners/active")
    public Result<List<Banner>> getActiveBanners() {
        return Result.success(bannerService.findActive());
    }

    // ==================== 管理端接口 ====================

    @GetMapping("/admin/banners")
    public Result<List<Banner>> listBanners(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Boolean isActive) {
        if (title != null && !title.isEmpty()) {
            return Result.success(bannerService.findByCondition(title, isActive));
        }
        return Result.success(bannerService.findAll());
    }

    @GetMapping("/admin/banners/{id}")
    public Result<Banner> getBanner(@PathVariable Integer id) {
        return Result.success(bannerService.findById(id));
    }

    @PostMapping("/admin/banners")
    public Result<Banner> createBanner(@Valid @RequestBody BannerCreateRequest request) {
        Banner banner = new Banner();
        BeanUtils.copyProperties(request, banner);
        return Result.success(bannerService.create(banner));
    }

    @PutMapping("/admin/banners/{id}")
    public Result<Banner> updateBanner(@PathVariable Integer id, @Valid @RequestBody BannerUpdateRequest request) {
        Banner banner = new Banner();
        BeanUtils.copyProperties(request, banner);
        return Result.success(bannerService.update(id, banner));
    }

    @DeleteMapping("/admin/banners/{id}")
    public Result<?> deleteBanner(@PathVariable Integer id) {
        bannerService.delete(id);
        return Result.success();
    }

    @PatchMapping("/admin/banners/{id}/toggle")
    public Result<Banner> toggleBanner(@PathVariable Integer id) {
        return Result.success(bannerService.toggleStatus(id));
    }

    @PostMapping("/admin/banners/upload")
    public Result<String> uploadImage(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error(ErrorCode.FILE_UPLOAD_FAILED);
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.contains(".")) {
            return Result.error(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }

        String extension = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
        if (!extension.matches("\\.(jpg|jpeg|png|gif|webp)$")) {
            return Result.error(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }

        String savedName = UUID.randomUUID().toString() + extension;
        String relativeDir = "banners";
        File baseDir = getUploadDir();
        File dir = new File(baseDir, relativeDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        try {
            File dest = new File(dir, savedName);
            file.transferTo(dest);
            String url = "/uploads/" + relativeDir + "/" + savedName;
            log.info("Banner图片上传成功: {}", url);
            return Result.success(url);
        } catch (IOException e) {
            log.error("Banner图片上传失败", e);
            return Result.error(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }
}
