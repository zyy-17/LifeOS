package com.lifeos.dashboard.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lifeos.auth.dto.AuthDtos;
import com.lifeos.auth.service.AuthService;
import com.lifeos.dashboard.dto.DashboardDtos;
import com.lifeos.focus.dto.FocusDtos;
import com.lifeos.focus.entity.FocusRecord;
import com.lifeos.focus.mapper.FocusRecordMapper;
import com.lifeos.focus.service.FocusService;
import com.lifeos.goal.dto.GoalDtos;
import com.lifeos.goal.service.GoalService;
import com.lifeos.habit.dto.HabitDtos;
import com.lifeos.habit.service.HabitService;
import com.lifeos.security.CurrentUserUtil;
import com.lifeos.task.dto.TaskDtos;
import com.lifeos.task.entity.Task;
import com.lifeos.task.mapper.TaskMapper;
import com.lifeos.task.service.TaskService;
import com.lifeos.user.entity.User;
import com.lifeos.user.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

@Service
public class DashboardService {
    private final UserMapper userMapper;
    private final TaskMapper taskMapper;
    private final TaskService taskService;
    private final HabitService habitService;
    private final FocusRecordMapper focusRecordMapper;
    private final FocusService focusService;
    private final GoalService goalService;

    public DashboardService(
            UserMapper userMapper,
            TaskMapper taskMapper,
            TaskService taskService,
            HabitService habitService,
            FocusRecordMapper focusRecordMapper,
            FocusService focusService,
            GoalService goalService
    ) {
        this.userMapper = userMapper;
        this.taskMapper = taskMapper;
        this.taskService = taskService;
        this.habitService = habitService;
        this.focusRecordMapper = focusRecordMapper;
        this.focusService = focusService;
        this.goalService = goalService;
    }

    public DashboardDtos.DashboardOverview getOverview() {
        Long userId = CurrentUserUtil.requireUserId();
        LocalDate today = LocalDate.now();
        User user = userMapper.selectById(userId);
        AuthDtos.UserInfo userInfo = AuthService.toUserInfo(user);

        // 1. 今日任务（BR-05: due_date = 今天且非已取消）
        List<Task> todayRaw = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getUserId, userId)
                .eq(Task::getDueDate, today)
                .ne(Task::getStatus, "CANCELLED"));
        List<TaskDtos.TaskView> todayViews = taskService.enrichTasks(todayRaw, userId, true);
        int todayTotal = todayViews.size();
        int todayDone = (int) todayViews.stream().filter(t -> "DONE".equals(t.status())).count();
        int todayRate = todayTotal == 0 ? 0 : (int) Math.round(todayDone * 100.0 / todayTotal);

        List<TaskDtos.TaskView> keyTasks = todayViews.stream()
                .sorted(Comparator
                        .comparingInt((TaskDtos.TaskView t) -> "DONE".equals(t.status()) ? 1 : 0)
                        .thenComparingInt(t -> priorityRank(t.priority())))
                .limit(6)
                .toList();

        // 今日含未勾满必带清单的任务提醒
        List<TaskDtos.TaskView> checklistAlerts = todayViews.stream()
                .filter(t -> !"DONE".equals(t.status()) && t.checklistTotal() > 0 && t.checklistChecked() < t.checklistTotal())
                .toList();

        // 2. 逾期未完成任务（BR-05: due_date < 今天且未完成，独立列出不污染今日完成率）
        List<Task> overdueRaw = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getUserId, userId)
                .lt(Task::getDueDate, today)
                .in(Task::getStatus, List.of("TODO", "IN_PROGRESS"))
                .orderByAsc(Task::getDueDate));
        List<TaskDtos.TaskView> overdueViews = taskService.enrichTasks(overdueRaw, userId, false);

        // 3. 今日习惯
        List<HabitDtos.HabitView> allActiveHabits = habitService.listForUser(userId, "ACTIVE");
        List<HabitDtos.HabitView> todayHabits = allActiveHabits.stream()
                .filter(HabitDtos.HabitView::scheduledToday)
                .toList();
        int habitChecked = (int) todayHabits.stream().filter(HabitDtos.HabitView::checkedToday).count();
        int maxStreak = allActiveHabits.stream().mapToInt(HabitDtos.HabitView::currentStreak).max().orElse(0);
        DashboardDtos.TodayHabitStats habitStats = new DashboardDtos.TodayHabitStats(
                todayHabits.size(), habitChecked, todayHabits.size() - habitChecked, maxStreak
        );

        // 4. 今日专注（自动先结算超时番茄钟）
        FocusDtos.ActiveFocusResponse activeResp = focusService.getActive();
        List<FocusRecord> todayCompletedFocus = focusRecordMapper.selectList(new LambdaQueryWrapper<FocusRecord>()
                .eq(FocusRecord::getUserId, userId)
                .eq(FocusRecord::getStatus, "COMPLETED")
                .ge(FocusRecord::getStartedAt, today.atStartOfDay())
                .lt(FocusRecord::getStartedAt, today.plusDays(1).atStartOfDay())
                .orderByDesc(FocusRecord::getEndedAt, FocusRecord::getId));
        long focusSec = todayCompletedFocus.stream().mapToLong(r -> r.getAccumulatedSec() == null ? 0L : r.getAccumulatedSec()).sum();
        FocusDtos.FocusView latestFocus = null;
        if (!todayCompletedFocus.isEmpty()) {
            FocusRecord latest = todayCompletedFocus.get(0);
            String taskTitle = null;
            if (latest.getTaskId() != null) {
                Task t = taskMapper.selectById(latest.getTaskId());
                if (t != null && userId.equals(t.getUserId())) taskTitle = t.getTitle();
            }
            latestFocus = new FocusDtos.FocusView(
                    latest.getId(), latest.getTaskId(), taskTitle, latest.getStatus(),
                    latest.getPlannedSec(), latest.getAccumulatedSec(), latest.getAccumulatedSec(),
                    0, latest.getStartedAt(), latest.getLastResumedAt(), latest.getPausedAt(),
                    latest.getEndedAt(), LocalDateTime.now()
            );
        }
        DashboardDtos.TodayFocusStats focusStats = new DashboardDtos.TodayFocusStats(
                focusSec, Math.round(focusSec / 60.0), todayCompletedFocus.size(), latestFocus, activeResp.active()
        );

        // 5. 进行中的长期目标
        List<GoalDtos.GoalView> activeGoals = goalService.buildGoalViewsForUser(userId, "IN_PROGRESS");

        return new DashboardDtos.DashboardOverview(
                userInfo,
                today,
                greetingByHour(LocalTime.now().getHour()),
                new DashboardDtos.TodayTaskStats(todayTotal, todayDone, todayTotal - todayDone, todayRate),
                keyTasks,
                overdueViews,
                checklistAlerts,
                habitStats,
                todayHabits,
                focusStats,
                activeGoals
        );
    }

    private int priorityRank(String priority) {
        return switch (priority == null ? "MEDIUM" : priority) {
            case "HIGH" -> 0;
            case "MEDIUM" -> 1;
            default -> 2;
        };
    }

    private String greetingByHour(int hour) {
        if (hour < 6) return "夜深了，注意休息";
        if (hour < 12) return "早上好，开启高效一天";
        if (hour < 14) return "中午好，记得适当休整";
        if (hour < 18) return "下午好，保持专注节奏";
        return "晚上好，适合总结与复盘";
    }
}
