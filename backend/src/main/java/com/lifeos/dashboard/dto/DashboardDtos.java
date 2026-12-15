package com.lifeos.dashboard.dto;

import com.lifeos.auth.dto.AuthDtos;
import com.lifeos.focus.dto.FocusDtos;
import com.lifeos.goal.dto.GoalDtos;
import com.lifeos.habit.dto.HabitDtos;
import com.lifeos.task.dto.TaskDtos;

import java.time.LocalDate;
import java.util.List;

public final class DashboardDtos {
    private DashboardDtos() {}

    public record TodayTaskStats(
            int total,
            int completed,
            int uncompleted,
            int completionRate
    ) {}

    public record TodayHabitStats(
            int scheduledTotal,
            int checkedCount,
            int uncheckedCount,
            int maxCurrentStreak
    ) {}

    public record TodayFocusStats(
            long totalFocusSec,
            long totalFocusMin,
            int sessionCount,
            FocusDtos.FocusView latestCompleted,
            FocusDtos.FocusView activeSession
    ) {}

    public record DashboardOverview(
            AuthDtos.UserInfo user,
            LocalDate today,
            String greeting,
            TodayTaskStats todayTasks,
            List<TaskDtos.TaskView> todayKeyTasks,
            List<TaskDtos.TaskView> overdueTasks,
            List<TaskDtos.TaskView> todayChecklistAlerts,
            TodayHabitStats habitStats,
            List<HabitDtos.HabitView> todayHabits,
            TodayFocusStats focusStats,
            List<GoalDtos.GoalView> activeGoals
    ) {}
}
