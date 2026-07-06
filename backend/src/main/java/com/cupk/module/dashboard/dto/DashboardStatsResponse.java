package com.cupk.module.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DashboardStatsResponse {
    private List<StatItem> weeklyStats;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class StatItem {
        private String label;
        private long value;
        private String color;
    }
}
