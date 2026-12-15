package com.lifeos.insight.dto;

import com.lifeos.goal.dto.GoalDtos;

import java.time.LocalDate;
import java.util.List;

public final class InsightDtos {
    private InsightDtos() {}

    public record NameValue(String name, long value, String color) {}

    public record DateValue(LocalDate date, long value) {}

    public record TaskInsight(
            int totalTasks,
            int completedTasks,
            int uncompletedTasks,
            int completionRate,
            List<NameValue> categoryDistribution,
            List<DateValue> dailyCompletedTrend
    ) {}

    public record FocusInsight(
            long totalFocusSec,
            long totalFocusMin,
            int sessionCount,
            long dailyAvgMin,
            List<DateValue> dailyFocusMinTrend,
            List<NameValue> taskFocusDistribution
    ) {}

    public record HabitStatItem(
            Long habitId,
            String name,
            String color,
            int checkinCount,
            int scheduledCount,
            int completionRate,
            int currentStreak
    ) {}

    public record HabitInsight(
            int totalCheckinsInRange,
            int weekCompletionRate,
            int monthCompletionRate,
            List<HabitStatItem> habitStats
    ) {}

    public record GoalInsight(
            int totalGoals,
            int inProgressGoals,
            int completedGoals,
            List<GoalDtos.GoalView> goals
    ) {}

    public record InsightSummary(
            String range,
            LocalDate startDate,
            LocalDate endDate,
            TaskInsight tasks,
            FocusInsight focus,
            HabitInsight habits,
            GoalInsight goals
    ) {}
}
