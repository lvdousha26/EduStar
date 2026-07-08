package com.cupk.module.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DashboardStatsResponse {

    // ========== 本周统计 (已有，保持兼容) ==========
    private List<StatItem> weeklyStats;

    // ========== 统计卡片 ==========
    private long totalStudents;
    private long totalLevels;
    private long totalAiOrders;
    private long totalAnnouncements;
    private long totalForumPosts;
    private long totalBanners;

    // ========== 图表数据 ==========
    private List<Integer> monthlyNewUsers;
    private List<Integer> dailyActiveUsers;
    private double aiPaidRatio;
    private long paidOrderCount;
    private long unpaidOrderCount;
    private List<ClassDistItem> classDistribution;

    // ========== 最近订单 ==========
    private List<RecentOrder> recentOrders;

    // ========== 内部类 ==========

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class StatItem {
        private String label;
        private long value;
        private String color;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ClassDistItem {
        private String name;
        private long value;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RecentOrder {
        private String orderNo;
        private BigDecimal amount;
        private int status;
        private String createTime;
    }
}
