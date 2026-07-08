package com.cupk.module.usercenter.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.forum.entity.ForumPost;
import com.cupk.module.forum.mapper.ForumMapper;
import com.cupk.module.usercenter.dto.FavoriteItemVO;
import com.cupk.module.usercenter.entity.UserFavorite;
import com.cupk.module.usercenter.mapper.UserFavoriteMapper;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 用户收藏服务
 *
 * @author edu-star
 * @since 1.1
 */
@Service
public class FavoriteService {

    private static final Set<String> VALID_TYPES = Set.of("course", "forum_post");

    private final UserFavoriteMapper favoriteMapper;
    private final ForumMapper forumMapper;
    private final JdbcTemplate jdbcTemplate;

    public FavoriteService(UserFavoriteMapper favoriteMapper,
                           ForumMapper forumMapper,
                           JdbcTemplate jdbcTemplate) {
        this.favoriteMapper = favoriteMapper;
        this.forumMapper = forumMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 切换收藏状态（收藏/取消收藏）
     */
    @Transactional
    public boolean toggleFavorite(String targetType, Long targetId) {
        validateTargetType(targetType);
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        validateTargetExists(targetType, targetId);

        int exists = favoriteMapper.existsByUserAndTarget(user.getUserId(), targetType, targetId);
        if (exists > 0) {
            favoriteMapper.deleteByUserAndTarget(user.getUserId(), targetType, targetId);
            return false;
        }

        UserFavorite favorite = new UserFavorite();
        favorite.setUserId(user.getUserId());
        favorite.setTargetType(targetType);
        favorite.setTargetId(targetId);
        favorite.setCreateTime(LocalDateTime.now());
        try {
            favoriteMapper.insert(favorite);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "已收藏，不可重复收藏");
        }
        return true;
    }

    /**
     * 查询收藏列表
     */
    public List<FavoriteItemVO> getFavorites(String targetType) {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        List<UserFavorite> favorites;
        if (targetType != null && !targetType.isEmpty()) {
            validateTargetType(targetType);
            favorites = favoriteMapper.findByUserIdAndType(user.getUserId(), targetType);
        } else {
            favorites = favoriteMapper.findByUserId(user.getUserId());
        }
        return buildItemVOs(favorites);
    }

    /**
     * 取消收藏
     */
    public void removeFavorite(Long favoriteId) {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        UserFavorite favorite = favoriteMapper.selectById(favoriteId);
        if (favorite == null || !favorite.getUserId().equals(user.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "收藏记录不存在");
        }
        favoriteMapper.deleteById(favoriteId);
    }

    /**
     * 检查是否已收藏
     */
    public boolean isFavorited(String targetType, Long targetId) {
        validateTargetType(targetType);
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        return favoriteMapper.existsByUserAndTarget(user.getUserId(), targetType, targetId) > 0;
    }

    private List<FavoriteItemVO> buildItemVOs(List<UserFavorite> favorites) {
        if (favorites.isEmpty()) return Collections.emptyList();

        // 按 targetType 分组批量查询
        List<Long> courseIds = new ArrayList<>();
        List<Long> postIds = new ArrayList<>();
        for (UserFavorite f : favorites) {
            if ("course".equals(f.getTargetType())) {
                courseIds.add(f.getTargetId());
            } else if ("forum_post".equals(f.getTargetType())) {
                postIds.add(f.getTargetId());
            }
        }

        Map<Long, String> courseTitles = new LinkedHashMap<>();
        Map<Long, String> postTitles = new LinkedHashMap<>();
        Map<Long, String> postAuthors = new LinkedHashMap<>();

        if (!courseIds.isEmpty()) {
            String inClause = courseIds.toString().replace('[', '(').replace(']', ')');
            List<Map<String, Object>> courses = jdbcTemplate.queryForList(
                    "SELECT id, name FROM course WHERE id IN " + inClause);
            for (Map<String, Object> row : courses) {
                courseTitles.put(((Number) row.get("id")).longValue(), (String) row.get("name"));
            }
        }

        if (!postIds.isEmpty()) {
            for (Long postId : postIds) {
                ForumPost post = forumMapper.findById(postId);
                if (post != null && !Boolean.TRUE.equals(post.getIsDeleted())) {
                    postTitles.put(postId, post.getTitle());
                    postAuthors.put(postId, post.getAuthorName());
                }
            }
        }

        List<FavoriteItemVO> result = new ArrayList<>();
        for (UserFavorite f : favorites) {
            String title = null;
            String subtitle = null;
            if ("course".equals(f.getTargetType())) {
                title = courseTitles.get(f.getTargetId());
            } else if ("forum_post".equals(f.getTargetType())) {
                title = postTitles.get(f.getTargetId());
                subtitle = postAuthors.get(f.getTargetId());
            }
            if (title == null) continue; // 目标已被删除，跳过
            result.add(FavoriteItemVO.builder()
                    .favoriteId(f.getId())
                    .targetType(f.getTargetType())
                    .targetId(f.getTargetId())
                    .title(title)
                    .subtitle(subtitle)
                    .createTime(f.getCreateTime())
                    .build());
        }
        return result;
    }

    private void validateTargetType(String targetType) {
        if (!VALID_TYPES.contains(targetType)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效的目标类型，仅支持 course / forum_post");
        }
    }

    private void validateTargetExists(String targetType, Long targetId) {
        if ("forum_post".equals(targetType)) {
            ForumPost post = forumMapper.findById(targetId);
            if (post == null || Boolean.TRUE.equals(post.getIsDeleted())) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "帖子不存在");
            }
        } else if ("course".equals(targetType)) {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM course WHERE id = ?", Integer.class, targetId);
            if (count == null || count == 0) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "课程不存在");
            }
        }
    }
}
