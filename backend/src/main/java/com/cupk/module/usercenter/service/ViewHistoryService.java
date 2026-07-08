package com.cupk.module.usercenter.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.forum.entity.ForumPost;
import com.cupk.module.forum.mapper.ForumMapper;
import com.cupk.module.usercenter.dto.ViewHistoryItemVO;
import com.cupk.module.usercenter.entity.UserViewHistory;
import com.cupk.module.usercenter.mapper.UserViewHistoryMapper;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 用户浏览记录服务
 *
 * @author edu-star
 * @since 1.1
 */
@Service
public class ViewHistoryService {

    private static final Set<String> VALID_TYPES = Set.of("course", "forum_post");
    private static final int MAX_RECORDS = 200;

    private final UserViewHistoryMapper historyMapper;
    private final ForumMapper forumMapper;
    private final JdbcTemplate jdbcTemplate;

    public ViewHistoryService(UserViewHistoryMapper historyMapper,
                               ForumMapper forumMapper,
                               JdbcTemplate jdbcTemplate) {
        this.historyMapper = historyMapper;
        this.forumMapper = forumMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 记录浏览（30分钟内同一目标不重复记录）
     */
    public void recordView(String targetType, Long targetId) {
        validateTargetType(targetType);
        CurrentUserInfo user = CurrentUserInfoHolder.get();

        int recent = historyMapper.countRecentView(user.getUserId(), targetType, targetId);
        if (recent > 0) return;

        UserViewHistory history = new UserViewHistory();
        history.setUserId(user.getUserId());
        history.setTargetType(targetType);
        history.setTargetId(targetId);
        history.setViewTime(LocalDateTime.now());
        historyMapper.insert(history);

        // 清理旧记录，保持每个用户最多 MAX_RECORDS 条
        historyMapper.deleteOldRecords(user.getUserId(), MAX_RECORDS);
    }

    /**
     * 查询浏览历史
     */
    public List<ViewHistoryItemVO> getHistory(String targetType) {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        List<UserViewHistory> records;
        if (targetType != null && !targetType.isEmpty()) {
            validateTargetType(targetType);
            records = historyMapper.findByUserIdAndType(user.getUserId(), targetType, 50);
        } else {
            records = historyMapper.findByUserId(user.getUserId(), 50);
        }
        return buildItemVOs(records);
    }

    private List<ViewHistoryItemVO> buildItemVOs(List<UserViewHistory> records) {
        if (records.isEmpty()) return Collections.emptyList();

        List<Long> courseIds = new ArrayList<>();
        List<Long> postIds = new ArrayList<>();
        for (UserViewHistory r : records) {
            if ("course".equals(r.getTargetType())) {
                courseIds.add(r.getTargetId());
            } else if ("forum_post".equals(r.getTargetType())) {
                postIds.add(r.getTargetId());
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

        List<ViewHistoryItemVO> result = new ArrayList<>();
        for (UserViewHistory r : records) {
            String title = null;
            String subtitle = null;
            if ("course".equals(r.getTargetType())) {
                title = courseTitles.get(r.getTargetId());
            } else if ("forum_post".equals(r.getTargetType())) {
                title = postTitles.get(r.getTargetId());
                subtitle = postAuthors.get(r.getTargetId());
            }
            if (title == null) continue;
            result.add(ViewHistoryItemVO.builder()
                    .recordId(r.getId())
                    .targetType(r.getTargetType())
                    .targetId(r.getTargetId())
                    .title(title)
                    .subtitle(subtitle)
                    .viewTime(r.getViewTime())
                    .build());
        }
        return result;
    }

    private void validateTargetType(String targetType) {
        if (!VALID_TYPES.contains(targetType)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效的目标类型，仅支持 course / forum_post");
        }
    }
}
