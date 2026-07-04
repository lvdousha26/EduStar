package com.cupk.module.banner.service;

import com.cupk.module.banner.entity.Banner;
import com.cupk.module.banner.mapper.BannerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BannerService {

    private final BannerMapper bannerMapper;

    public List<Banner> findActive() {
        return bannerMapper.findActive();
    }

    public List<Banner> findAll() {
        return bannerMapper.findAll();
    }

    public Banner findById(Integer id) {
        Banner banner = bannerMapper.findById(id);
        if (banner == null) {
            throw new IllegalArgumentException("Banner不存在");
        }
        return banner;
    }

    public List<Banner> findByCondition(String title, Boolean isActive) {
        return bannerMapper.findByCondition(title, isActive);
    }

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

    public Banner update(Integer id, Banner banner) {
        Banner existing = findById(id);
        banner.setId(id);
        bannerMapper.update(banner);
        return bannerMapper.findById(id);
    }

    public void delete(Integer id) {
        findById(id);
        bannerMapper.deleteById(id);
    }

    public Banner toggleStatus(Integer id) {
        Banner banner = findById(id);
        boolean newStatus = !banner.getIsActive();
        bannerMapper.toggleStatus(id, newStatus);
        banner.setIsActive(newStatus);
        return banner;
    }
}
