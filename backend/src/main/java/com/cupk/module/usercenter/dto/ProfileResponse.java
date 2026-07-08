package com.cupk.module.usercenter.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 个人资料响应
 * <p>
 * 对应接口文档 v1.0 第 3.1.4 节。
 *
 * @author edu-star
 * @since 1.0
 */
@Data
public class ProfileResponse {

    private Integer userId;
    private String username;
    private String realName;
    private String email;
    private String phone;
    private String major;
    private String subject;
    private Long avatarFileId;
    private String avatarUrl;
    private String coverImageUrl;
    private String signature;
    private Integer status;
    private String statusName;
    private List<RoleInfo> roles;
    private ClassInfo classInfo;
    private LearningStats learningStats;
    private String createdTime;
    private String lastLoginTime;

    @Data
    public static class RoleInfo {
        private String roleCode;
        private String roleName;
    }

    @Data
    public static class ClassInfo {
        private Long classId;
        private String className;
        private String teacherName;
        private Integer studentCount;
        private String inviteCode;
    }

    @Data
    public static class LearningStats {
        private int totalCoins;
        private int continuousDays;
        private int maxContinuousDays;
        private int passedLevels;
        private int completedHomeworks;
        private boolean aiUnlocked;
        private int forumPosts;
        private int favoriteCount;
        private List<Map<String, Object>> heatmapData;
    }

    @Data
    public static class AvatarResult {
        private Long avatarFileId;
        private String avatarUrl;
    }

    @Data
    public static class CoverImageResult {
        private Long coverFileId;
        private String coverImageUrl;
    }
}
