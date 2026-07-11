package com.cupk.module.usercenter.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.common.infrastructure.UserStatus;
import com.cupk.module.classes.entity.Class;
import com.cupk.module.classes.entity.UserClass;
import com.cupk.module.classes.mapper.ClassMapper;
import com.cupk.module.classes.mapper.UserClassMapper;
import com.cupk.module.file.entity.FileMetadata;
import com.cupk.module.file.service.FileMetadataService;
import com.cupk.module.role.entity.SysRole;
import com.cupk.module.role.service.RoleService;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.service.UserService;
import com.cupk.module.usercenter.dto.AvatarUpdateRequest;
import com.cupk.module.usercenter.dto.ChangePasswordRequest;
import com.cupk.module.usercenter.dto.CoverImageUpdateRequest;
import com.cupk.module.usercenter.dto.ProfileResponse;
import com.cupk.module.usercenter.dto.UpdateProfileRequest;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 个人中心业务服务
 * <p>
 * 提供个人资料查询与修改、密码修改、头像/背景图更新、角色查询、班级查询等功能。
 * 对应接口文档 v1.0 第 3 章。
 *
 * @author edu-star
 * @since 1.0
 */
@Service
public class UserCenterService {

    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final UserService userService;
    private final RoleService roleService;
    private final PasswordEncoder passwordEncoder;
    private final FileMetadataService fileMetadataService;
    private final UserClassMapper userClassMapper;
    private final ClassMapper classMapper;
    private final JdbcTemplate jdbcTemplate;

    public UserCenterService(UserService userService,
                             RoleService roleService,
                             PasswordEncoder passwordEncoder,
                             FileMetadataService fileMetadataService,
                             UserClassMapper userClassMapper,
                             ClassMapper classMapper,
                             JdbcTemplate jdbcTemplate) {
        this.userService = userService;
        this.roleService = roleService;
        this.passwordEncoder = passwordEncoder;
        this.fileMetadataService = fileMetadataService;
        this.userClassMapper = userClassMapper;
        this.classMapper = classMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 查询当前登录用户个人资料
     */
    public ProfileResponse getProfile() {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());

        ProfileResponse response = new ProfileResponse();
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        response.setRealName(user.getRealName());
        response.setEmail(user.getEmail());
        response.setPhone(user.getPhone());
        response.setMajor(user.getMajor());
        response.setSubject(user.getSubject());
        response.setAvatarUrl(user.getAvatarUrl());
        response.setCoverImageUrl(user.getCoverImage());
        response.setSignature(user.getSignature());
        response.setStatus(user.getStatus());
        response.setStatusName(UserStatus.labelOf(user.getStatus()));

        // 角色信息
        SysRole role = roleService.getRoleByUserId(user.getId());
        if (role != null) {
            ProfileResponse.RoleInfo roleInfo = new ProfileResponse.RoleInfo();
            roleInfo.setRoleCode(role.getRoleName());
            roleInfo.setRoleName(RoleService.getRoleDisplayName(role.getRoleName()));
            response.setRoles(List.of(roleInfo));
        } else {
            response.setRoles(Collections.emptyList());
        }

        // 班级信息
        response.setClassInfo(buildClassInfo(user.getId()));

        // 学习统计
        response.setLearningStats(buildLearningStats(user.getId()));

        response.setCreatedTime(formatDateTime(user.getCreateTime()));
        response.setLastLoginTime(formatDateTime(user.getLastLoginTime()));
        return response;
    }

    /**
     * 修改当前登录用户个人资料
     */
    @Transactional
    public void updateProfile(UpdateProfileRequest request) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setMajor(request.getMajor());
        user.setSignature(request.getSignature());
        userService.updateById(user);
    }

    /**
     * 修改登录密码
     */
    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());

        // 校验原密码
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.WRONG_OLD_PASSWORD);
        }

        // 校验两次新密码一致
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "两次输入的密码不一致");
        }

        // 新密码不能与原密码相同
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "新密码不能与原密码相同");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userService.updateById(user);
    }

    /**
     * 修改个人头像
     *
     * @return 更新后的头像文件 ID 和 URL
     */
    @Transactional
    public ProfileResponse.AvatarResult updateAvatar(AvatarUpdateRequest request) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());

        FileMetadata fileMeta = fileMetadataService.getById(request.getAvatarFileId());
        if (fileMeta == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "头像文件不存在");
        }

        user.setAvatarUrl(fileMeta.getUrl());
        userService.updateById(user);

        ProfileResponse.AvatarResult result = new ProfileResponse.AvatarResult();
        result.setAvatarFileId(request.getAvatarFileId());
        result.setAvatarUrl(fileMeta.getUrl());
        return result;
    }

    /**
     * 修改个人背景图
     *
     * @return 更新后的背景图文件 ID 和 URL
     */
    @Transactional
    public ProfileResponse.CoverImageResult updateCoverImage(CoverImageUpdateRequest request) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());

        FileMetadata fileMeta = fileMetadataService.getById(request.getCoverFileId());
        if (fileMeta == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "背景图文件不存在");
        }

        user.setCoverImage(fileMeta.getUrl());
        userService.updateById(user);

        ProfileResponse.CoverImageResult result = new ProfileResponse.CoverImageResult();
        result.setCoverFileId(request.getCoverFileId());
        result.setCoverImageUrl(fileMeta.getUrl());
        return result;
    }

    /**
     * 重置头像为默认
     */
    @Transactional
    public void resetAvatar() {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());
        user.setAvatarUrl(null);
        userService.updateById(user);
    }

    /**
     * 重置背景图为默认
     */
    @Transactional
    public void resetCoverImage() {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());
        user.setCoverImage(null);
        userService.updateById(user);
    }

    /**
     * 查询当前用户角色信息
     */
    public List<ProfileResponse.RoleInfo> getRoles() {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());
        SysRole role = roleService.getRoleByUserId(user.getId());
        if (role == null) {
            return Collections.emptyList();
        }
        ProfileResponse.RoleInfo roleInfo = new ProfileResponse.RoleInfo();
        roleInfo.setRoleCode(role.getRoleName());
        roleInfo.setRoleName(RoleService.getRoleDisplayName(role.getRoleName()));
        return List.of(roleInfo);
    }

    /**
     * 查询当前学生所属班级信息
     */
    public ProfileResponse.ClassInfo getClassInfo() {
        return buildClassInfo(CurrentUserInfoHolder.get().getUserId());
    }

    private ProfileResponse.ClassInfo buildClassInfo(Integer userId) {
        List<UserClass> userClasses = userClassMapper.findByUserId(userId);
        if (userClasses == null || userClasses.isEmpty()) {
            return null;
        }
        UserClass uc = userClasses.get(0);
        Class c = classMapper.findByIdWithInfo(uc.getClassId());
        if (c == null) {
            return null;
        }
        ProfileResponse.ClassInfo info = new ProfileResponse.ClassInfo();
        info.setClassId((long) c.getId());
        info.setClassName(c.getClassName());
        info.setTeacherName(c.getTeacherName());
        info.setStudentCount(c.getStudentCount());
        info.setInviteCode(c.getInviteCode());
        return info;
    }

    private ProfileResponse.LearningStats buildLearningStats(Integer userId) {
        ProfileResponse.LearningStats stats = new ProfileResponse.LearningStats();

        // 闯关完成数
        Integer passedLevels = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_level_progress WHERE user_id = ? AND is_completed = 1", Integer.class, userId);
        stats.setPassedLevels(passedLevels != null ? passedLevels : 0);

        // 作业提交数
        Integer homeworks = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM homework_submission WHERE student_id = ?", Integer.class, userId);
        stats.setCompletedHomeworks(homeworks != null ? homeworks : 0);

        // 论坛发帖数
        Integer posts = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM forum_post WHERE author_id = ? AND is_deleted = 0", Integer.class, userId);
        stats.setForumPosts(posts != null ? posts : 0);

        // AI解锁（有任意 AI 会话即视为解锁）
        Integer aiSessions = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ai_chat_session WHERE user_id = ? AND is_deleted = 0", Integer.class, userId);
        stats.setAiUnlocked(aiSessions != null && aiSessions > 0);

        // 金币（按完成关卡数 * 10 估算）
        stats.setTotalCoins(stats.getPassedLevels() * 10);

        // 收藏数
        Integer favoriteCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_favorite WHERE user_id = ?", Integer.class, userId);
        stats.setFavoriteCount(favoriteCount != null ? favoriteCount : 0);

        // 当月热力图数据
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());

        String heatmapSql = """
                SELECT activity_date, SUM(minutes) AS total_minutes FROM (
                    SELECT s.user_id, DATE(m.create_time) AS activity_date, 15 AS minutes
                    FROM ai_chat_message m
                    JOIN ai_chat_session s ON m.session_id = s.id
                    WHERE m.role = 'user' AND s.user_id = ?
                    UNION ALL
                    SELECT user_id, DATE(completion_time), 30
                    FROM user_level_progress
                    WHERE is_completed = 1 AND user_id = ?
                    UNION ALL
                    SELECT student_id, DATE(submit_time), 20
                    FROM oj_submission
                    WHERE student_id = ?
                    UNION ALL
                    SELECT student_id, DATE(submit_time), 25
                    FROM homework_submission
                    WHERE student_id = ?
                ) t
                WHERE activity_date BETWEEN ? AND ?
                GROUP BY activity_date ORDER BY activity_date
                """;

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                heatmapSql, userId, userId, userId, userId, monthStart, monthEnd);

        // 构建当月每一天的热力图数据
        Map<LocalDate, Integer> dateCounts = new LinkedHashMap<>();
        int daysInMonth = monthEnd.getDayOfMonth();
        for (int d = 1; d <= daysInMonth; d++) {
            dateCounts.put(LocalDate.of(today.getYear(), today.getMonthValue(), d), 0);
        }
        for (Map<String, Object> row : rows) {
            LocalDate date = ((java.sql.Date) row.get("activity_date")).toLocalDate();
            int minutes = ((Number) row.get("total_minutes")).intValue();
            dateCounts.put(date, minutes);
        }

        List<Map<String, Object>> heatmapData = new ArrayList<>();
        for (Map.Entry<LocalDate, Integer> entry : dateCounts.entrySet()) {
            heatmapData.add(Map.of("date", entry.getKey().toString(), "count", entry.getValue()));
        }
        stats.setHeatmapData(heatmapData);

        // 计算连续学习天数（从今天向前数）
        int continuousDays = 0;
        int maxContinuousDays = 0;
        int currentStreak = 0;
        for (int d = 0; d < 30; d++) {
            LocalDate checkDate = today.minusDays(d);
            Integer count = dateCounts.get(checkDate);
            if (count != null && count > 0) {
                currentStreak++;
                if (d == 0) {
                    continuousDays = 1;
                } else if (d == currentStreak - 1) {
                    continuousDays = currentStreak;
                }
                if (currentStreak > maxContinuousDays) {
                    maxContinuousDays = currentStreak;
                }
            } else {
                currentStreak = 0;
            }
        }
        stats.setContinuousDays(continuousDays);
        stats.setMaxContinuousDays(maxContinuousDays);

        return stats;
    }

    private String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.format(DATETIME_FORMATTER);
    }
}
