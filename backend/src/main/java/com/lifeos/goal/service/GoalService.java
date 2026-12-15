package com.lifeos.goal.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lifeos.common.BusinessException;
import com.lifeos.goal.dto.GoalDtos;
import com.lifeos.goal.entity.Goal;
import com.lifeos.goal.entity.GoalMilestone;
import com.lifeos.goal.mapper.GoalMapper;
import com.lifeos.goal.mapper.GoalMilestoneMapper;
import com.lifeos.security.CurrentUserUtil;
import com.lifeos.task.dto.TaskDtos;
import com.lifeos.task.entity.Task;
import com.lifeos.task.mapper.TaskMapper;
import com.lifeos.task.service.TaskService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class GoalService {
    private static final Set<String> VALID_GOAL_STATUS = Set.of("NOT_STARTED", "IN_PROGRESS", "COMPLETED", "PAUSED", "ABANDONED");
    private static final Set<String> VALID_PRIORITY = Set.of("HIGH", "MEDIUM", "LOW");

    private final GoalMapper goalMapper;
    private final GoalMilestoneMapper milestoneMapper;
    private final TaskMapper taskMapper;
    private final TaskService taskService;

    public GoalService(GoalMapper goalMapper, GoalMilestoneMapper milestoneMapper, TaskMapper taskMapper, TaskService taskService) {
        this.goalMapper = goalMapper;
        this.milestoneMapper = milestoneMapper;
        this.taskMapper = taskMapper;
        this.taskService = taskService;
    }

    public List<GoalDtos.GoalView> list(String status) {
        Long userId = CurrentUserUtil.requireUserId();
        LambdaQueryWrapper<Goal> qw = new LambdaQueryWrapper<Goal>().eq(Goal::getUserId, userId);
        if (status != null && !status.isBlank()) {
            qw.eq(Goal::getStatus, status.trim().toUpperCase(Locale.ROOT));
        }
        qw.orderByDesc(Goal::getUpdatedAt, Goal::getId);
        List<Goal> goals = goalMapper.selectList(qw);
        return buildGoalViews(goals, userId, false);
    }

    public GoalDtos.GoalView getDetail(Long id) {
        Long userId = CurrentUserUtil.requireUserId();
        Goal goal = requireOwnedGoal(id, userId);
        return buildGoalViews(List.of(goal), userId, true).get(0);
    }

    @Transactional
    public GoalDtos.GoalView createGoal(GoalDtos.GoalRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        LocalDateTime now = LocalDateTime.now();
        Goal g = new Goal();
        g.setUserId(userId);
        g.setTitle(req.title().trim());
        g.setDescription(req.description());
        g.setCategory(req.category() == null ? null : req.category().trim());
        g.setStartDate(req.startDate());
        g.setTargetDate(req.targetDate());
        g.setStatus(normalizeStatus(req.status(), "IN_PROGRESS"));
        g.setPriority(normalizePriority(req.priority()));
        g.setCreatedAt(now);
        g.setUpdatedAt(now);
        goalMapper.insert(g);
        return getDetail(g.getId());
    }

    @Transactional
    public GoalDtos.GoalView updateGoal(Long id, GoalDtos.GoalRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        Goal existing = requireOwnedGoal(id, userId);
        goalMapper.update(null, new LambdaUpdateWrapper<Goal>()
                .eq(Goal::getId, id)
                .eq(Goal::getUserId, userId)
                .set(Goal::getTitle, req.title().trim())
                .set(Goal::getDescription, req.description())
                .set(Goal::getCategory, req.category() == null ? null : req.category().trim())
                .set(Goal::getStartDate, req.startDate())
                .set(Goal::getTargetDate, req.targetDate())
                .set(Goal::getStatus, normalizeStatus(req.status(), existing.getStatus()))
                .set(Goal::getPriority, normalizePriority(req.priority()))
                .set(Goal::getUpdatedAt, LocalDateTime.now()));
        return getDetail(id);
    }

    @Transactional
    public void deleteGoal(Long id) {
        Long userId = CurrentUserUtil.requireUserId();
        requireOwnedGoal(id, userId);
        List<GoalMilestone> milestones = milestoneMapper.selectList(new LambdaQueryWrapper<GoalMilestone>()
                .eq(GoalMilestone::getGoalId, id)
                .eq(GoalMilestone::getUserId, userId));
        if (!milestones.isEmpty()) {
            List<Long> msIds = milestones.stream().map(GoalMilestone::getId).toList();
            // BR-12: 删除目标前先将所有关联任务 milestone_id 置 NULL，绝不删任务
            taskMapper.update(null, new LambdaUpdateWrapper<Task>()
                    .eq(Task::getUserId, userId)
                    .in(Task::getMilestoneId, msIds)
                    .set(Task::getMilestoneId, null)
                    .set(Task::getUpdatedAt, LocalDateTime.now()));
            milestoneMapper.delete(new LambdaQueryWrapper<GoalMilestone>()
                    .eq(GoalMilestone::getGoalId, id)
                    .eq(GoalMilestone::getUserId, userId));
        }
        goalMapper.deleteById(id);
    }

    @Transactional
    public GoalDtos.MilestoneView createMilestone(Long goalId, GoalDtos.MilestoneRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        requireOwnedGoal(goalId, userId);
        Long cnt = milestoneMapper.selectCount(new LambdaQueryWrapper<GoalMilestone>()
                .eq(GoalMilestone::getGoalId, goalId)
                .eq(GoalMilestone::getUserId, userId));
        LocalDateTime now = LocalDateTime.now();
        GoalMilestone ms = new GoalMilestone();
        ms.setGoalId(goalId);
        ms.setUserId(userId);
        ms.setTitle(req.title().trim());
        ms.setDescription(req.description());
        ms.setSortOrder(req.sortOrder() != null ? req.sortOrder() : (cnt == null ? 0 : cnt.intValue()));
        ms.setStartDate(req.startDate());
        ms.setDueDate(req.dueDate());
        ms.setStatus(normalizeStatus(req.status(), "IN_PROGRESS"));
        ms.setCreatedAt(now);
        ms.setUpdatedAt(now);
        milestoneMapper.insert(ms);
        return new GoalDtos.MilestoneView(
                ms.getId(), goalId, ms.getTitle(), ms.getDescription(), ms.getSortOrder(),
                ms.getStartDate(), ms.getDueDate(), ms.getStatus(), 0, 0, null, Collections.emptyList()
        );
    }

    @Transactional
    public GoalDtos.MilestoneView updateMilestone(Long milestoneId, GoalDtos.MilestoneRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        GoalMilestone existing = requireOwnedMilestone(milestoneId, userId);
        int sortOrder = req.sortOrder() != null ? req.sortOrder() : (existing.getSortOrder() == null ? 0 : existing.getSortOrder());
        String status = normalizeStatus(req.status(), existing.getStatus());
        milestoneMapper.update(null, new LambdaUpdateWrapper<GoalMilestone>()
                .eq(GoalMilestone::getId, milestoneId)
                .eq(GoalMilestone::getUserId, userId)
                .set(GoalMilestone::getTitle, req.title().trim())
                .set(GoalMilestone::getDescription, req.description())
                .set(GoalMilestone::getSortOrder, sortOrder)
                .set(GoalMilestone::getStartDate, req.startDate())
                .set(GoalMilestone::getDueDate, req.dueDate())
                .set(GoalMilestone::getStatus, status)
                .set(GoalMilestone::getUpdatedAt, LocalDateTime.now()));
        GoalDtos.GoalView detail = getDetail(existing.getGoalId());
        return detail.milestones().stream()
                .filter(m -> m.id().equals(milestoneId))
                .findFirst()
                .orElseThrow(() -> BusinessException.notFound("阶段目标不存在"));
    }

    @Transactional
    public void deleteMilestone(Long milestoneId) {
        Long userId = CurrentUserUtil.requireUserId();
        requireOwnedMilestone(milestoneId, userId);
        // BR-12: 删除阶段时先解除关联任务绑定，保留任务
        taskMapper.update(null, new LambdaUpdateWrapper<Task>()
                .eq(Task::getUserId, userId)
                .eq(Task::getMilestoneId, milestoneId)
                .set(Task::getMilestoneId, null)
                .set(Task::getUpdatedAt, LocalDateTime.now()));
        milestoneMapper.deleteById(milestoneId);
    }

    public List<GoalDtos.GoalView> buildGoalViewsForUser(Long userId, String statusFilter) {
        LambdaQueryWrapper<Goal> qw = new LambdaQueryWrapper<Goal>().eq(Goal::getUserId, userId);
        if (statusFilter != null && !statusFilter.isBlank()) {
            qw.eq(Goal::getStatus, statusFilter);
        }
        qw.orderByDesc(Goal::getUpdatedAt, Goal::getId);
        return buildGoalViews(goalMapper.selectList(qw), userId, false);
    }

    private List<GoalDtos.GoalView> buildGoalViews(List<Goal> goals, Long userId, boolean includeTasks) {
        if (goals == null || goals.isEmpty()) return Collections.emptyList();
        List<Long> goalIds = goals.stream().map(Goal::getId).toList();
        List<GoalMilestone> allMilestones = milestoneMapper.selectList(new LambdaQueryWrapper<GoalMilestone>()
                .eq(GoalMilestone::getUserId, userId)
                .in(GoalMilestone::getGoalId, goalIds)
                .orderByAsc(GoalMilestone::getSortOrder, GoalMilestone::getId));

        Map<Long, List<GoalMilestone>> msByGoal = allMilestones.stream()
                .collect(Collectors.groupingBy(GoalMilestone::getGoalId));

        List<Long> allMsIds = allMilestones.stream().map(GoalMilestone::getId).toList();
        List<Task> allTasks = allMsIds.isEmpty() ? Collections.emptyList() :
                taskMapper.selectList(new LambdaQueryWrapper<Task>()
                        .eq(Task::getUserId, userId)
                        .in(Task::getMilestoneId, allMsIds)
                        .orderByAsc(Task::getDueDate, Task::getId));

        Map<Long, List<Task>> tasksByMs = allTasks.stream().collect(Collectors.groupingBy(Task::getMilestoneId));
        Map<Long, List<TaskDtos.TaskView>> taskViewsByMs = Collections.emptyMap();
        if (includeTasks && !allTasks.isEmpty()) {
            List<TaskDtos.TaskView> enriched = taskService.enrichTasks(allTasks, userId, true);
            taskViewsByMs = enriched.stream().collect(Collectors.groupingBy(TaskDtos.TaskView::milestoneId));
        }

        List<GoalDtos.GoalView> results = new ArrayList<>();
        for (Goal g : goals) {
            List<GoalMilestone> gMilestones = msByGoal.getOrDefault(g.getId(), Collections.emptyList());
            int totalValid = 0;
            int totalDone = 0;
            int emptyMsCount = 0;
            List<GoalDtos.MilestoneView> msViews = new ArrayList<>();

            for (GoalMilestone ms : gMilestones) {
                List<Task> msTasks = tasksByMs.getOrDefault(ms.getId(), Collections.emptyList());
                // BR-10: 排除已取消任务
                int msValid = (int) msTasks.stream().filter(t -> !"CANCELLED".equals(t.getStatus())).count();
                int msDone = (int) msTasks.stream().filter(t -> "DONE".equals(t.getStatus())).count();
                if (msValid == 0) {
                    emptyMsCount++;
                }
                totalValid += msValid;
                totalDone += msDone;
                Integer msProgress = msValid == 0 ? null : (int) Math.round(msDone * 100.0 / msValid);
                List<TaskDtos.TaskView> tViews = includeTasks
                        ? taskViewsByMs.getOrDefault(ms.getId(), Collections.emptyList())
                        : Collections.emptyList();
                msViews.add(new GoalDtos.MilestoneView(
                        ms.getId(), ms.getGoalId(), ms.getTitle(), ms.getDescription(),
                        ms.getSortOrder() == null ? 0 : ms.getSortOrder(),
                        ms.getStartDate(), ms.getDueDate(), ms.getStatus(),
                        msValid, msDone, msProgress, tViews
                ));
            }

            Integer goalProgress = totalValid == 0 ? null : (int) Math.round(totalDone * 100.0 / totalValid);
            results.add(new GoalDtos.GoalView(
                    g.getId(), g.getTitle(), g.getDescription(), g.getCategory(),
                    g.getStartDate(), g.getTargetDate(), g.getStatus(), g.getPriority(),
                    gMilestones.size(), emptyMsCount, emptyMsCount > 0,
                    totalValid, totalDone, goalProgress,
                    g.getCreatedAt(), g.getUpdatedAt(), msViews
            ));
        }
        return results;
    }

    private Goal requireOwnedGoal(Long id, Long userId) {
        Goal g = goalMapper.selectOne(new LambdaQueryWrapper<Goal>()
                .eq(Goal::getId, id)
                .eq(Goal::getUserId, userId));
        if (g == null) throw BusinessException.notFound("长期目标不存在");
        return g;
    }

    private GoalMilestone requireOwnedMilestone(Long id, Long userId) {
        GoalMilestone m = milestoneMapper.selectOne(new LambdaQueryWrapper<GoalMilestone>()
                .eq(GoalMilestone::getId, id)
                .eq(GoalMilestone::getUserId, userId));
        if (m == null) throw BusinessException.notFound("阶段目标不存在");
        return m;
    }

    private String normalizeStatus(String raw, String fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        String val = raw.trim().toUpperCase(Locale.ROOT);
        if (!VALID_GOAL_STATUS.contains(val)) {
            throw BusinessException.badRequest("目标状态不合法");
        }
        return val;
    }

    private String normalizePriority(String raw) {
        if (raw == null || raw.isBlank()) return "MEDIUM";
        String val = raw.trim().toUpperCase(Locale.ROOT);
        if (!VALID_PRIORITY.contains(val)) {
            throw BusinessException.badRequest("目标优先级仅支持 HIGH、MEDIUM、LOW");
        }
        return val;
    }
}
