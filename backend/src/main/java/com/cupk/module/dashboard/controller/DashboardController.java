package com.cupk.module.dashboard.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.common.infrastructure.Result;
import com.cupk.module.ai.entity.AiChatMessage;
import com.cupk.module.ai.entity.AiPaymentOrder;
import com.cupk.module.ai.mapper.AiChatMessageMapper;
import com.cupk.module.ai.mapper.AiPaymentOrderMapper;
import com.cupk.module.announcement.mapper.AnnouncementMapper;
import com.cupk.module.banner.mapper.BannerMapper;
import com.cupk.module.challenge.entity.Level;
import com.cupk.module.challenge.entity.UserLevelProgress;
import com.cupk.module.challenge.mapper.LevelMapper;
import com.cupk.module.challenge.mapper.UserLevelProgressMapper;
import com.cupk.module.classes.entity.Class;
import com.cupk.module.classes.mapper.ClassMapper;
import com.cupk.module.dashboard.dto.DashboardStatsResponse;
import com.cupk.module.dashboard.dto.DashboardStatsResponse.ClassDistItem;
import com.cupk.module.dashboard.dto.DashboardStatsResponse.RecentOrder;
import com.cupk.module.dashboard.dto.DashboardStatsResponse.StatItem;
import com.cupk.module.forum.mapper.ForumMapper;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final UserMapper userMapper;
    private final AiChatMessageMapper aiChatMessageMapper;
    private final UserLevelProgressMapper userLevelProgressMapper;
    private final ForumMapper forumMapper;
    private final LevelMapper levelMapper;
    private final AiPaymentOrderMapper aiPaymentOrderMapper;
    private final ClassMapper classMapper;
    private final AnnouncementMapper announcementMapper;
    private final BannerMapper bannerMapper;
    private final JdbcTemplate jdbcTemplate;

    @GetMapping("/stats")
    public Result<DashboardStatsResponse> getWeeklyStats() {
        LocalDateTime weekStart = LocalDateTime.now()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .with(LocalTime.MIN);

        // ---- 本周统计 (保持现有逻辑) ----
        long newStudents = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .ge(User::getCreateTime, weekStart));
        long aiConversations = aiChatMessageMapper.selectCount(new LambdaQueryWrapper<AiChatMessage>()
                .ge(AiChatMessage::getCreateTime, weekStart)
                .eq(AiChatMessage::getRole, "user"));
        long challengeCompleted = userLevelProgressMapper.selectCount(new LambdaQueryWrapper<UserLevelProgress>()
                .ge(UserLevelProgress::getCompletionTime, weekStart)
                .eq(UserLevelProgress::getIsCompleted, 1));
        long newPosts = forumMapper.countPostsSince(weekStart);

        List<StatItem> weeklyStats = List.of(
                new StatItem("本周新增学生", newStudents, "#409eff"),
                new StatItem("本周 AI 对话数", aiConversations, "#67c23a"),
                new StatItem("本周闯关完成", challengeCompleted, "#e6a23c"),
                new StatItem("本周新增帖子", newPosts, "#8e44ad")
        );

        // ---- 统计卡片 ----
        long totalStudents = userMapper.selectCount(null);
        long totalLevels = levelMapper.selectCount(null);
        long totalAiOrders = aiPaymentOrderMapper.selectCount(null);
        long totalAnnouncements = announcementMapper.selectCount(null);
        Long totalForumPosts = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM forum_post WHERE is_deleted = 0", Long.class);
        long totalBanners = bannerMapper.countAll();

        // ---- 月度新增用户 (近12个月) ----
        List<Integer> monthlyNewUsers = computeMonthlyNewUsers();

        // ---- 每日活跃用户 (近30天，多表UNION近似) ----
        List<Integer> dailyActiveUsers = computeDailyActiveUsers();

        // ---- AI付费占比 ----
        long paidCount = aiPaymentOrderMapper.selectCount(
                new LambdaQueryWrapper<AiPaymentOrder>().eq(AiPaymentOrder::getStatus, 1));
        long unpaidCount = aiPaymentOrderMapper.selectCount(
                new LambdaQueryWrapper<AiPaymentOrder>().eq(AiPaymentOrder::getStatus, 0));
        double aiPaidRatio = (paidCount + unpaidCount) > 0
                ? Math.round(paidCount * 1000.0 / (paidCount + unpaidCount)) / 10.0
                : 0.0;

        // ---- 班级人数分布 (换算为占最大值的百分比) ----
        List<ClassDistItem> classDistributionRaw = classMapper.findAllWithInfo().stream()
                .map(c -> new ClassDistItem(c.getClassName(), c.getStudentCount()))
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .collect(Collectors.toList());
        long maxCount = classDistributionRaw.stream()
                .mapToLong(ClassDistItem::getValue).max().orElse(1);
        List<ClassDistItem> classDistribution = classDistributionRaw.stream()
                .map(c -> new ClassDistItem(c.getName(),
                        Math.round(c.getValue() * 100.0 / maxCount)))
                .collect(Collectors.toList());

        // ---- 最近AI订单 ----
        List<AiPaymentOrder> orders = aiPaymentOrderMapper.selectList(
                new LambdaQueryWrapper<AiPaymentOrder>()
                        .orderByDesc(AiPaymentOrder::getCreateTime)
                        .last("LIMIT 10"));
        List<RecentOrder> recentOrders = orders.stream()
                .map(o -> new RecentOrder(
                        o.getOrderNo(), o.getAmount(), o.getStatus(),
                        o.getCreateTime() != null ? o.getCreateTime().toString() : null))
                .collect(Collectors.toList());

        // ---- 组装响应 ----
        DashboardStatsResponse response = new DashboardStatsResponse();
        response.setWeeklyStats(weeklyStats);
        response.setTotalStudents(totalStudents);
        response.setTotalLevels(totalLevels);
        response.setTotalAiOrders(totalAiOrders);
        response.setTotalAnnouncements(totalAnnouncements);
        response.setTotalForumPosts(totalForumPosts != null ? totalForumPosts : 0);
        response.setTotalBanners(totalBanners);
        response.setMonthlyNewUsers(monthlyNewUsers);
        response.setDailyActiveUsers(dailyActiveUsers);
        response.setAiPaidRatio(aiPaidRatio);
        response.setPaidOrderCount(paidCount);
        response.setUnpaidOrderCount(unpaidCount);
        response.setClassDistribution(classDistribution);
        response.setRecentOrders(recentOrders);

        return Result.success(response);
    }

    private List<Integer> computeMonthlyNewUsers() {
        LocalDateTime twelveMonthsAgo = LocalDateTime.now()
                .minusMonths(12).withDayOfMonth(1).with(LocalTime.MIN);
        List<User> users = userMapper.selectList(new LambdaQueryWrapper<User>()
                .ge(User::getCreateTime, twelveMonthsAgo));

        int[] counts = new int[12];
        for (User u : users) {
            if (u.getCreateTime() != null) {
                counts[u.getCreateTime().getMonthValue() - 1]++;
            }
        }
        return Arrays.stream(counts).boxed().collect(Collectors.toList());
    }

    private List<Integer> computeDailyActiveUsers() {
        LocalDate thirtyDaysAgo = LocalDate.now().minusDays(30);
        String sql = """
                SELECT activity_date, COUNT(DISTINCT user_id) AS cnt FROM (
                    SELECT DISTINCT s.user_id AS user_id, DATE(m.create_time) AS activity_date
                    FROM ai_chat_message m
                    JOIN ai_chat_session s ON m.session_id = s.id
                    WHERE m.create_time >= ? AND m.role = 'user'
                    UNION
                    SELECT DISTINCT user_id, DATE(completion_time) FROM user_level_progress
                    WHERE completion_time >= ? AND is_completed = 1
                    UNION
                    SELECT DISTINCT author_id, DATE(create_time) FROM forum_post
                    WHERE create_time >= ? AND is_deleted = 0
                    UNION
                    SELECT DISTINCT author_id, DATE(create_time) FROM forum_comment
                    WHERE create_time >= ? AND is_deleted = 0
                    UNION
                    SELECT DISTINCT student_id, DATE(submit_time) FROM oj_submission
                    WHERE submit_time >= ?
                    UNION
                    SELECT DISTINCT student_id, DATE(submit_time) FROM homework_submission
                    WHERE submit_time >= ?
                ) t GROUP BY activity_date ORDER BY activity_date
                """;

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                sql, thirtyDaysAgo, thirtyDaysAgo, thirtyDaysAgo,
                thirtyDaysAgo, thirtyDaysAgo, thirtyDaysAgo);

        Map<LocalDate, Integer> dateCounts = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            LocalDate date = ((java.sql.Date) row.get("activity_date")).toLocalDate();
            int cnt = ((Number) row.get("cnt")).intValue();
            dateCounts.put(date, cnt);
        }

        List<Integer> result = new ArrayList<>(30);
        for (int i = 0; i < 30; i++) {
            LocalDate date = thirtyDaysAgo.plusDays(i);
            result.add(dateCounts.getOrDefault(date, 0));
        }
        return result;
    }
}
