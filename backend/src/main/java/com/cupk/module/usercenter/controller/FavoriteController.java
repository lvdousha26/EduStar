package com.cupk.module.usercenter.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.usercenter.dto.FavoriteItemVO;
import com.cupk.module.usercenter.dto.FavoriteRequest;
import com.cupk.module.usercenter.service.FavoriteService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 用户收藏接口控制器
 *
 * @author edu-star
 * @since 1.1
 */
@RestController
@RequestMapping("/api/user-center/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    /**
     * 切换收藏状态（收藏/取消收藏）
     */
    @PostMapping("/toggle")
    public Result<Map<String, Object>> toggle(@Valid @RequestBody FavoriteRequest request) {
        boolean favorited = favoriteService.toggleFavorite(request.getTargetType(), request.getTargetId());
        return Result.success(Map.of("favorited", favorited));
    }

    /**
     * 查询收藏列表
     */
    @GetMapping
    public Result<List<FavoriteItemVO>> list(@RequestParam(required = false) String type) {
        List<FavoriteItemVO> favorites = favoriteService.getFavorites(type);
        return Result.success(favorites);
    }

    /**
     * 取消收藏（按收藏ID）
     */
    @DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id) {
        favoriteService.removeFavorite(id);
        return Result.success();
    }

    /**
     * 检查是否已收藏
     */
    @GetMapping("/check")
    public Result<Map<String, Object>> check(@RequestParam String targetType,
                                              @RequestParam Long targetId) {
        boolean favorited = favoriteService.isFavorited(targetType, targetId);
        return Result.success(Map.of("favorited", favorited));
    }
}
