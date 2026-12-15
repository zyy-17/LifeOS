package com.lifeos.insight.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lifeos.common.BusinessException;
import com.lifeos.focus.entity.FocusRecord;
import com.lifeos.focus.mapper.FocusRecordMapper;
import com.lifeos.focus.service.FocusService;
import com.lifeos.goal.dto.GoalDtos;
import com.lifeos.goal.service.GoalService;
import com.lifeos.habit.entity.Habit;
import com.lifeos.habit.entity.HabitRecord;
import com.lifeos.habit.mapper.HabitMapper;
import com.lifeos.habit.mapper.HabitRecordMapper;
import com.lifeos.habit.service.HabitService;
import com.lifeos.insight.dto.InsightDtos;
import com.lifeos.security.CurrentUserUtil;
import com.lifeos.task.entity.Task;
import com.lifeos.task.entity.TaskCategory;
import com.lifeos.task.mapper.TaskCategoryMapper;
import com.lifeos.task.mapper.TaskMapper;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InsightService {
    private final TaskMapper taskMapper;
    private final TaskCategoryMapper categoryMapper;
    private final FocusRecordMapper focusRecordMapper;
    private final FocusService focusService;
    private final HabitMapper habitMapper;
    private final HabitRecordMapper habitRecordMapper;
    private final GoalService goalService;

    public InsightService(
            TaskMapper taskMapper,
            TaskCategoryMapper categoryMapper,
            FocusRecordMapper focusRecordMapper,
            FocusService focusService,
            HabitMapper habitMapper,
            HabitRecordMapper habitRecordMapper,
            GoalService goalService
    ) {
        this.taskMapper = taskMapper;
        this.categoryMapper = categoryMapper;
        this.focusRecordMapper = focusRecordMapper;
        this.focusService = focusService;
        this.habitMapper = habitMapper;
        this.habitRecordMapper = habitRecordMapper;
        this.goalService = goalService;
    }

    public InsightDtos.InsightSummary getSummary(String range, LocalDate customStart, LocalDate customEnd) {
        Long userId = CurrentUserUtil.requireUserId();
        focusService.settleExpiredForUser(userId);

        LocalDate today = LocalDate.now();
        String normRange = (range == null || range.isBlank()) ? "7d" : range.trim().toLowerCase(Locale.ROOT);
        LocalDate startDate;
        LocalDate endDate = today;

        switch (normRange) {
            case "today" -> startDate = today;
            case "30d" -> startDate = today.minusDays(29);
            case "month" -> startDate = today.withDayOfMonth(1);
            case "custom" -> {
                if (customStart == null || customEnd == null) {
                    throw BusinessException.badRequest("自定义日期范围必须同时提供 start 与 end");
                }
                if (customEnd.isBefore(customStart)) {
                    throw BusinessException.badRequest("结束日期不能早于开始日期");
                }
                if (ChronoUnit.DAYS.between(customStart, customEnd) > 365) {
                    throw BusinessException.badRequest("自定义统计跨度不能超过 365 天");
                }
                startDate = customStart;
                endDate = customEnd;
            }
            default -> {
                normRange = "7d";
                startDate = today.minusDays(6);
            }
        }

        InsightDtos.TaskInsight taskInsight = buildTaskInsight(userId, startDate, endDate);
        InsightDtos.FocusInsight focusInsight = buildFocusInsight(userId, startDate, endDate);
        InsightDtos.HabitInsight habitInsight = buildHabitInsight(userId, startDate, endDate, today);
        InsightDtos.GoalInsight goalInsight = buildGoalInsight(userId);

        return new InsightDtos.InsightSummary(normRange, startDate, endDate, taskInsight, focusInsight, habitInsight, goalInsight);
    }

    private InsightDtos.TaskInsight buildTaskInsight(Long userId, LocalDate start, LocalDate end) {
        List<Task> allUserTasks = taskMapper.selectList(new LambdaQueryWrapper<Task>().eq(Task::getUserId, userId));
        Map<Long, TaskCategory> catMap = categoryMapper.selectList(new LambdaQueryWrapper<TaskCategory>().eq(TaskCategory::getUserId, userId))
                .stream().collect(Collectors.toMap(TaskCategory::getId, Function.identity(), (a, b) -> a));

        List<Task> rangeValidTasks = allUserTasks.stream()
                .filter(t -> !"CANCELLED".equals(t.getStatus()))
                .filter(t -> {
                    LocalDate refDate = t.getDueDate() != null ? t.getDueDate() : t.getCreatedAt().toLocalDate();
                    return !refDate.isBefore(start) && !refDate.isAfter(end);
                })
                .toList();

        int total = rangeValidTasks.size();
        int completed = (int) rangeValidTasks.stream().filter(t -> "DONE".equals(t.getStatus())).count();
        int uncompleted = total - completed;
        int rate = total == 0 ? 0 : (int) Math.round(completed * 100.0 / total);

        Map<String, Long> catCounts = new LinkedHashMap<>();
        Map<String, String> catColors = new HashMap<>();
        for (Task t : rangeValidTasks) {
            TaskCategory c = t.getCategoryId() == null ? null : catMap.get(t.getCategoryId());
            String name = c == null ? "未分类" : c.getName();
            String color = c == null ? "#94A3B8" : c.getColor();
            catCounts.merge(name, 1L, Long::sum);
            catColors.putIfAbsent(name, color);
        }
        List<InsightDtos.NameValue> catDist = catCounts.entrySet().stream()
                .map(e -> new InsightDtos.NameValue(e.getKey(), e.getValue(), catColors.get(e.getKey())))
                .toList();

        Map<LocalDate, Long> dailyDoneMap = allUserTasks.stream()
                .filter(t -> "DONE".equals(t.getStatus()) && t.getCompletedAt() != null)
                .map(t -> t.getCompletedAt().toLocalDate())
                .filter(d -> !d.isBefore(start) && !d.isAfter(end))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        List<InsightDtos.DateValue> trend = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            trend.add(new InsightDtos.DateValue(d, dailyDoneMap.getOrDefault(d, 0L)));
        }
        return new InsightDtos.TaskInsight(total, completed, uncompleted, rate, catDist, trend);
    }

    private InsightDtos.FocusInsight buildFocusInsight(Long userId, LocalDate start, LocalDate end) {
        // BR-18 & BR-22: 仅统计 COMPLETED 有效专注记录
        List<FocusRecord> records = focusRecordMapper.selectList(new LambdaQueryWrapper<FocusRecord>()
                .eq(FocusRecord::getUserId, userId)
                .eq(FocusRecord::getStatus, "COMPLETED")
                .ge(FocusRecord::getStartedAt, start.atStartOfDay())
                .lt(FocusRecord::getStartedAt, end.plusDays(1).atStartOfDay()));

        long totalSec = records.stream().mapToLong(r -> r.getAccumulatedSec() == null ? 0L : r.getAccumulatedSec()).sum();
        long totalMin = Math.round(totalSec / 60.0);
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        long dailyAvgMin = days <= 0 ? 0 : Math.round(totalMin * 1.0 / days);

        Map<LocalDate, Long> secByDay = records.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getStartedAt().toLocalDate(),
                        Collectors.summingLong(r -> r.getAccumulatedSec() == null ? 0L : r.getAccumulatedSec())
                ));
        List<InsightDtos.DateValue> dailyTrend = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            long sec = secByDay.getOrDefault(d, 0L);
            dailyTrend.add(new InsightDtos.DateValue(d, Math.round(sec / 60.0)));
        }

        Set<Long> taskIds = records.stream().map(FocusRecord::getTaskId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Task> taskMap = taskIds.isEmpty() ? Collections.emptyMap() :
                taskMapper.selectList(new LambdaQueryWrapper<Task>().eq(Task::getUserId, userId).in(Task::getId, taskIds))
                        .stream().collect(Collectors.toMap(Task::getId, Function.identity(), (a, b) -> a));

        Map<String, Long> secByTask = new LinkedHashMap<>();
        for (FocusRecord r : records) {
            Task t = r.getTaskId() == null ? null : taskMap.get(r.getTaskId());
            String label = t == null ? "自由专注" : t.getTitle();
            secByTask.merge(label, r.getAccumulatedSec() == null ? 0L : r.getAccumulatedSec(), Long::sum);
        }
        String[] palette = {"#3B82F6", "#6366F1", "#10B981", "#F59E0B", "#EC4899", "#8B5CF6", "#14B8A6"};
        List<InsightDtos.NameValue> taskDist = new ArrayList<>();
        int idx = 0;
        for (Map.Entry<String, Long> e : secByTask.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(8)
                .toList()) {
            taskDist.add(new InsightDtos.NameValue(e.getKey(), Math.max(1L, Math.round(e.getValue() / 60.0)), palette[idx++ % palette.length]));
        }

        return new InsightDtos.FocusInsight(totalSec, totalMin, records.size(), dailyAvgMin, dailyTrend, taskDist);
    }

    private InsightDtos.HabitInsight buildHabitInsight(Long userId, LocalDate start, LocalDate end, LocalDate today) {
        List<Habit> activeHabits = habitMapper.selectList(new LambdaQueryWrapper<Habit>()
                .eq(Habit::getUserId, userId)
                .isNull(Habit::getDeletedAt)
                .eq(Habit::getStatus, "ACTIVE"));

        // 区间打卡总数包含所有历史真实打卡（含已逻辑删除习惯的历史打卡，符合 BR-15）
        List<HabitRecord> allUserRecords = habitRecordMapper.selectList(new LambdaQueryWrapper<HabitRecord>()
                .eq(HabitRecord::getUserId, userId));

        int totalInRange = (int) allUserRecords.stream()
                .filter(r -> !r.getCheckinDate().isBefore(start) && !r.getCheckinDate().isAfter(end))
                .count();

        Map<Long, Set<LocalDate>> recByHabit = allUserRecords.stream()
                .collect(Collectors.groupingBy(
                        HabitRecord::getHabitId,
                        Collectors.mapping(HabitRecord::getCheckinDate, Collectors.toSet())
                ));

        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate monthStart = today.withDayOfMonth(1);
        int weekScheduledSum = 0, weekDoneSum = 0;
        int monthScheduledSum = 0, monthDoneSum = 0;

        List<InsightDtos.HabitStatItem> items = new ArrayList<>();
        LocalDate effectiveRangeEnd = end.isAfter(today) ? today : end;
        for (Habit h : activeHabits) {
            Set<LocalDate> dates = recByHabit.getOrDefault(h.getId(), Collections.emptySet());
            int rDone = (int) dates.stream().filter(d -> !d.isBefore(start) && !d.isAfter(effectiveRangeEnd)).count();
            int rSched = HabitService.countScheduledDays(h, start, effectiveRangeEnd);
            int rRate = rSched == 0 ? 0 : (int) Math.min(100, Math.round(rDone * 100.0 / rSched));
            int streak = HabitService.calculateCurrentStreak(h, dates, today);
            items.add(new InsightDtos.HabitStatItem(h.getId(), h.getName(), h.getColor(), rDone, rSched, rRate, streak));

            weekScheduledSum += HabitService.countScheduledDays(h, weekStart, today);
            weekDoneSum += (int) dates.stream().filter(d -> !d.isBefore(weekStart) && !d.isAfter(today)).count();
            monthScheduledSum += HabitService.countScheduledDays(h, monthStart, today);
            monthDoneSum += (int) dates.stream().filter(d -> !d.isBefore(monthStart) && !d.isAfter(today)).count();
        }

        int weekRate = weekScheduledSum == 0 ? 0 : (int) Math.min(100, Math.round(weekDoneSum * 100.0 / weekScheduledSum));
        int monthRate = monthScheduledSum == 0 ? 0 : (int) Math.min(100, Math.round(monthDoneSum * 100.0 / monthScheduledSum));
        return new InsightDtos.HabitInsight(totalInRange, weekRate, monthRate, items);
    }

    private InsightDtos.GoalInsight buildGoalInsight(Long userId) {
        List<GoalDtos.GoalView> goals = goalService.buildGoalViewsForUser(userId, null);
        int inProgress = (int) goals.stream().filter(g -> "IN_PROGRESS".equals(g.status())).count();
        int completed = (int) goals.stream().filter(g -> "COMPLETED".equals(g.status())).count();
        return new InsightDtos.GoalInsight(goals.size(), inProgress, completed, goals);
    }
}
