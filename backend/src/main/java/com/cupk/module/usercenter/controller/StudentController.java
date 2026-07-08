package com.cupk.module.usercenter.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
public class StudentController {

    private final JdbcTemplate jdbcTemplate;

    @GetMapping("/heatmap")
    public Result<Map<String, Object>> getHeatmap(
            @RequestParam int month,
            @RequestParam int year) {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        int userId = user.getUserId();

        LocalDate monthStart = LocalDate.of(year, month, 1);
        LocalDate monthEnd = monthStart.plusMonths(1).minusDays(1);

        String sql = """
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
                sql, userId, userId, userId, userId, monthStart, monthEnd);

        Map<LocalDate, Integer> dateCounts = new LinkedHashMap<>();
        int daysInMonth = monthEnd.getDayOfMonth();
        for (int d = 1; d <= daysInMonth; d++) {
            dateCounts.put(LocalDate.of(year, month, d), 0);
        }
        for (Map<String, Object> row : rows) {
            LocalDate date = ((java.sql.Date) row.get("activity_date")).toLocalDate();
            int minutes = ((Number) row.get("total_minutes")).intValue();
            dateCounts.put(date, minutes);
        }

        List<Map<String, Object>> values = new ArrayList<>();
        for (Map.Entry<LocalDate, Integer> entry : dateCounts.entrySet()) {
            values.add(Map.of("date", entry.getKey().toString(), "count", entry.getValue()));
        }

        return Result.success(Map.of("values", values));
    }
}
