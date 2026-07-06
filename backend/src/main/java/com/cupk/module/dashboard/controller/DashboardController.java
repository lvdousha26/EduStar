package com.cupk.module.dashboard.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.common.infrastructure.Result;
import com.cupk.module.ai.entity.AiChatMessage;
import com.cupk.module.ai.mapper.AiChatMessageMapper;
import com.cupk.module.challenge.entity.UserLevelProgress;
import com.cupk.module.challenge.mapper.UserLevelProgressMapper;
import com.cupk.module.dashboard.dto.DashboardStatsResponse;
import com.cupk.module.forum.mapper.ForumMapper;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final UserMapper userMapper;
    private final AiChatMessageMapper aiChatMessageMapper;
    private final UserLevelProgressMapper userLevelProgressMapper;
    private final ForumMapper forumMapper;

    @GetMapping("/stats")
    public Result<DashboardStatsResponse> getWeeklyStats() {
        LocalDateTime weekStart = LocalDateTime.now()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .with(LocalTime.MIN);

        long newStudents = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .ge(User::getCreateTime, weekStart));

        long aiConversations = aiChatMessageMapper.selectCount(new LambdaQueryWrapper<AiChatMessage>()
                .ge(AiChatMessage::getCreateTime, weekStart)
                .eq(AiChatMessage::getRole, "user"));

        long challengeCompleted = userLevelProgressMapper.selectCount(new LambdaQueryWrapper<UserLevelProgress>()
                .ge(UserLevelProgress::getCompletionTime, weekStart)
                .eq(UserLevelProgress::getIsCompleted, 1));

        long newPosts = forumMapper.countPostsSince(weekStart);

        List<DashboardStatsResponse.StatItem> stats = List.of(
                new DashboardStatsResponse.StatItem("本周新增学生", newStudents, "#409eff"),
                new DashboardStatsResponse.StatItem("本周 AI 对话数", aiConversations, "#67c23a"),
                new DashboardStatsResponse.StatItem("本周闯关完成", challengeCompleted, "#e6a23c"),
                new DashboardStatsResponse.StatItem("本周新增帖子", newPosts, "#8e44ad")
        );

        return Result.success(new DashboardStatsResponse(stats));
    }
}
