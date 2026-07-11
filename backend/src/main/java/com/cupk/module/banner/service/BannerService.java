package com.cupk.module.banner.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.banner.dto.BannerSortUpdateRequest;
import com.cupk.module.banner.entity.Banner;
import com.cupk.module.banner.mapper.BannerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BannerService {

    private final BannerMapper bannerMapper;
    private final BannerFileStorageService bannerFileStorageService;

    public List<Banner> findActive() {
        return bannerMapper.findActive();
    }

    public List<Banner> findAll() {
        return bannerMapper.findAll();
    }

    public Banner findById(Integer id) {
        Banner banner = bannerMapper.findById(id);
        if (banner == null) {
            throw new BusinessException(ErrorCode.BANNER_NOT_FOUND);
        }
        return banner;
    }

    public List<Banner> findByCondition(String title, Boolean isActive) {
        return bannerMapper.findByCondition(title, isActive);
    }

    @Transactional
    public Banner create(Banner banner) {
        if (banner.getSortOrder() == null) {
            banner.setSortOrder(0);
        }
        if (banner.getIsActive() == null) {
            banner.setIsActive(true);
        }
        bannerMapper.insert(banner);
        return banner;
    }

    @Transactional
    public Banner update(Integer id, Banner banner) {
        Banner existing = findById(id);
        banner.setId(id);

        boolean imageReplaced = banner.getImageUrl() != null
                && !banner.getImageUrl().isBlank()
                && !banner.getImageUrl().equals(existing.getImageUrl());
        Banner mergedBanner = mergeBanner(banner, existing);
        bannerMapper.update(mergedBanner);

        if (imageReplaced) {
            bannerFileStorageService.deleteBannerImageByUrl(existing.getImageUrl());
        }
        return bannerMapper.findById(id);
    }

    @Transactional
    public void delete(Integer id) {
        Banner existing = findById(id);
        bannerMapper.deleteById(id);
        bannerFileStorageService.deleteBannerImageByUrl(existing.getImageUrl());
    }

    @Transactional
    public Banner toggleStatus(Integer id) {
        Banner banner = findById(id);
        boolean newStatus = !banner.getIsActive();
        bannerMapper.toggleStatus(id, newStatus);
        banner.setIsActive(newStatus);
        return banner;
    }

    @Transactional
    public void saveSortOrder(List<BannerSortUpdateRequest> updates) {
        if (updates == null || updates.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "排序数据不能为空");
        }
        for (BannerSortUpdateRequest update : updates) {
            if (update.getId() == null || update.getSortOrder() == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "排序参数不完整");
            }
            findById(update.getId());
            bannerMapper.updateSortOrder(update.getId(), update.getSortOrder());
        }
    }

    private Banner mergeBanner(Banner requestBanner, Banner existing) {
        Banner merged = new Banner();
        merged.setId(requestBanner.getId());
        merged.setImageUrl(requestBanner.getImageUrl() != null ? requestBanner.getImageUrl() : existing.getImageUrl());
        merged.setTitle(requestBanner.getTitle() != null ? requestBanner.getTitle() : existing.getTitle());
        merged.setSubtitle(requestBanner.getSubtitle() != null ? requestBanner.getSubtitle() : existing.getSubtitle());
        merged.setButtonText(requestBanner.getButtonText() != null ? requestBanner.getButtonText() : existing.getButtonText());
        merged.setButtonLink(requestBanner.getButtonLink() != null ? requestBanner.getButtonLink() : existing.getButtonLink());
        merged.setBgColor(requestBanner.getBgColor() != null ? requestBanner.getBgColor() : existing.getBgColor());
        merged.setSortOrder(requestBanner.getSortOrder() != null ? requestBanner.getSortOrder() : existing.getSortOrder());
        merged.setIsActive(requestBanner.getIsActive() != null ? requestBanner.getIsActive() : existing.getIsActive());
        merged.setCreateTime(existing.getCreateTime());
        merged.setUpdateTime(existing.getUpdateTime());
        return merged;
    }
}