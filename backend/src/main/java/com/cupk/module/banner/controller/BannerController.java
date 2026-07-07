package com.cupk.module.banner.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.banner.dto.BannerCreateRequest;
import com.cupk.module.banner.dto.BannerSortUpdateRequest;
import com.cupk.module.banner.dto.BannerUpdateRequest;
import com.cupk.module.banner.entity.Banner;
import com.cupk.module.banner.service.BannerFileStorageService;
import com.cupk.module.banner.service.BannerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BannerController {

    private final BannerService bannerService;
    private final BannerFileStorageService bannerFileStorageService;

    @GetMapping("/banners/active")
    public Result<List<Banner>> getActiveBanners() {
        return Result.success(bannerService.findActive());
    }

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
        return Result.success(bannerFileStorageService.storeBannerImage(file));
    }

    @PutMapping("/admin/banners/sort")
    public Result<?> saveSortOrder(@RequestBody List<BannerSortUpdateRequest> updates) {
        bannerService.saveSortOrder(updates);
        return Result.success();
    }
}

