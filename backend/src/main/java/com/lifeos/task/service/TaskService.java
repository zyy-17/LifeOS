package com.lifeos.task.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lifeos.common.BusinessException;
import com.lifeos.common.PageResult;
import com.lifeos.focus.entity.FocusRecord;
import com.lifeos.focus.mapper.FocusRecordMapper;
import com.lifeos.goal.entity.Goal;
import com.lifeos.goal.entity.GoalMilestone;
import com.lifeos.goal.mapper.GoalMapper;
import com.lifeos.goal.mapper.GoalMilestoneMapper;
import com.lifeos.security.CurrentUserUtil;
import com.lifeos.task.dto.TaskDtos;
import com.lifeos.task.entity.Task;
import com.lifeos.task.entity.TaskCategory;
import com.lifeos.task.entity.TaskChecklistItem;
import com.lifeos.task.mapper.TaskCategoryMapper;
import com.lifeos.task.mapper.TaskChecklistItemMapper;
import com.lifeos.task.mapper.TaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TaskService {
    private static final Set<String> VALID_PRIORITIES = Set.of("HIGH", "MEDIUM", "LOW");
    private static final Set<String> VALID_STATUSES = Set.of("TODO", "IN_PROGRESS", "DONE", "CANCELLED");

    private final TaskMapper taskMapper;
    private final TaskCategoryMapper categoryMapper;
    private final GoalMilestoneMapper milestoneMapper;
    private final GoalMapper goalMapper;
    private final TaskChecklistItemMapper checklistItemMapper;
    private final ChecklistTemplateService templateService;
    private final FocusRecordMapper focusRecordMapper;

    public TaskService(
            TaskMapper taskMapper,
            TaskCategoryMapper categoryMapper,
            GoalMilestoneMapper milestoneMapper,
            GoalMapper goalMapper,
            TaskChecklistItemMapper checklistItemMapper,
            ChecklistTemplateService templateService,
            FocusRecordMapper focusRecordMapper
    ) {
        this.taskMapper = taskMapper;
        this.categoryMapper = categoryMapper;
        this.milestoneMapper = milestoneMapper;
        this.goalMapper = goalMapper;
        this.checklistItemMapper = checklistItemMapper;
        this.templateService = templateService;
        this.focusRecordMapper = focusRecordMapper;
    }

    public PageResult<TaskDtos.TaskView> list(
            String keyword,
            String status,
            String priority,
            Long categoryId,
            Long milestoneId,
            String dateScope,
            LocalDate date,
            int page,
            int size
    ) {
        Long userId = CurrentUserUtil.requireUserId();
        LambdaQueryWrapper<Task> qw = new LambdaQueryWrapper<Task>().eq(Task::getUserId, userId);

        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            qw.and(w -> w.like(Task::getTitle, kw).or().like(Task::getDescription, kw));
        }
        if (status != null && !status.isBlank()) {
            qw.eq(Task::getStatus, status.trim().toUpperCase(Locale.ROOT));
        }
        if (priority != null && !priority.isBlank()) {
            qw.eq(Task::getPriority, priority.trim().toUpperCase(Locale.ROOT));
        }
        if (categoryId != null) {
            qw.eq(Task::getCategoryId, categoryId);
        }
        if (milestoneId != null) {
            qw.eq(Task::getMilestoneId, milestoneId);
        }
        LocalDate today = LocalDate.now();
        if (date != null) {
            qw.eq(Task::getDueDate, date);
        } else if (dateScope != null && !dateScope.isBlank()) {
            switch (dateScope.toLowerCase(Locale.ROOT)) {
                case "today" -> qw.eq(Task::getDueDate, today).ne(Task::getStatus, "CANCELLED");
                case "overdue" -> qw.lt(Task::getDueDate, today).in(Task::getStatus, List.of("TODO", "IN_PROGRESS"));
                case "inbox" -> qw.isNull(Task::getDueDate);
                case "upcoming" -> qw.gt(Task::getDueDate, today).ne(Task::getStatus, "CANCELLED");
                default -> {}
            }
        }
        qw.orderByAsc(Task::getDueDate).orderByDesc(Task::getCreatedAt);

        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<Task> p = taskMapper.selectPage(new Page<>(safePage, safeSize), qw);
        List<TaskDtos.TaskView> views = enrichTasks(p.getRecords(), userId, true);
        return new PageResult<>(views, p.getTotal(), p.getCurrent(), p.getSize());
    }

    public TaskDtos.TaskView getById(Long id) {
        Long userId = CurrentUserUtil.requireUserId();
        Task task = requireOwnedTask(id, userId);
        return enrichTasks(List.of(task), userId, true).get(0);
    }

    @Transactional
    public TaskDtos.TaskView create(TaskDtos.TaskRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        String priority = normalizePriority(req.priority());
        String status = normalizeStatus(req.status(), "TODO");
        validateOwnedLinks(userId, req.categoryId(), req.milestoneId());

        LocalDateTime now = LocalDateTime.now();
        Task t = new Task();
        t.setUserId(userId);
        t.setTitle(req.title().trim());
        t.setDescription(req.description());
        t.setCategoryId(req.categoryId());
        t.setMilestoneId(req.milestoneId());
        t.setPriority(priority);
        t.setStatus(status);
        t.setStartDate(req.startDate());
        t.setDueDate(req.dueDate());
        t.setEstimatedMin(req.estimatedMin());
        t.setCompletedAt("DONE".equals(status) ? now : null);
        t.setCreatedAt(now);
        t.setUpdatedAt(now);
        taskMapper.insert(t);
        return enrichTasks(List.of(t), userId, true).get(0);
    }

    @Transactional
    public TaskDtos.TaskView update(Long id, TaskDtos.TaskRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        Task existing = requireOwnedTask(id, userId);
        String priority = normalizePriority(req.priority());
        String status = normalizeStatus(req.status(), existing.getStatus());
        validateOwnedLinks(userId, req.categoryId(), req.milestoneId());

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime completedAt = existing.getCompletedAt();
        if ("DONE".equals(status) && !"DONE".equals(existing.getStatus())) {
            completedAt = now;
        } else if (!"DONE".equals(status)) {
            completedAt = null;
        }

        taskMapper.update(null, new LambdaUpdateWrapper<Task>()
                .eq(Task::getId, id)
                .eq(Task::getUserId, userId)
                .set(Task::getTitle, req.title().trim())
                .set(Task::getDescription, req.description())
                .set(Task::getCategoryId, req.categoryId())
                .set(Task::getMilestoneId, req.milestoneId())
                .set(Task::getPriority, priority)
                .set(Task::getStatus, status)
                .set(Task::getStartDate, req.startDate())
                .set(Task::getDueDate, req.dueDate())
                .set(Task::getEstimatedMin, req.estimatedMin())
                .set(Task::getCompletedAt, completedAt)
                .set(Task::getUpdatedAt, now));

        return getById(id);
    }

    @Transactional
    public TaskDtos.TaskView updateStatus(Long id, String rawStatus) {
        Long userId = CurrentUserUtil.requireUserId();
        Task existing = requireOwnedTask(id, userId);
        String status = normalizeStatus(rawStatus, null);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime completedAt = "DONE".equals(status)
                ? (existing.getCompletedAt() != null ? existing.getCompletedAt() : now)
                : null;

        taskMapper.update(null, new LambdaUpdateWrapper<Task>()
                .eq(Task::getId, id)
                .eq(Task::getUserId, userId)
                .set(Task::getStatus, status)
                .set(Task::getCompletedAt, completedAt)
                .set(Task::getUpdatedAt, now));

        return getById(id);
    }

    @Transactional
    public void delete(Long id) {
        Long userId = CurrentUserUtil.requireUserId();
        requireOwnedTask(id, userId);
        // BR-07: 删除任务级联清理必带清单项；同时解绑专注记录外键以保留历史专注统计
        checklistItemMapper.delete(new LambdaQueryWrapper<TaskChecklistItem>()
                .eq(TaskChecklistItem::getTaskId, id)
                .eq(TaskChecklistItem::getUserId, userId));
        focusRecordMapper.update(null, new LambdaUpdateWrapper<FocusRecord>()
                .eq(FocusRecord::getUserId, userId)
                .eq(FocusRecord::getTaskId, id)
                .set(FocusRecord::getTaskId, null));
        taskMapper.deleteById(id);
    }

    @Transactional
    public int postponeOverdueToToday(List<Long> taskIds) {
        Long userId = CurrentUserUtil.requireUserId();
        LocalDate today = LocalDate.now();
        LambdaUpdateWrapper<Task> uw = new LambdaUpdateWrapper<Task>()
                .eq(Task::getUserId, userId)
                .lt(Task::getDueDate, today)
                .in(Task::getStatus, List.of("TODO", "IN_PROGRESS"))
                .set(Task::getDueDate, today)
                .set(Task::getUpdatedAt, LocalDateTime.now());
        if (taskIds != null && !taskIds.isEmpty()) {
            uw.in(Task::getId, taskIds);
        }
        return taskMapper.update(null, uw);
    }

    public List<TaskDtos.CalendarDaySummary> getCalendar(String monthStr) {
        Long userId = CurrentUserUtil.requireUserId();
        YearMonth ym = (monthStr == null || monthStr.isBlank()) ? YearMonth.now() : YearMonth.parse(monthStr.trim());
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        List<Task> tasks = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getUserId, userId)
                .ge(Task::getDueDate, start)
                .le(Task::getDueDate, end)
                .orderByAsc(Task::getDueDate, Task::getId));
        List<TaskDtos.TaskView> views = enrichTasks(tasks, userId, true);

        Map<LocalDate, List<TaskDtos.TaskView>> grouped = views.stream()
                .filter(v -> v.dueDate() != null)
                .collect(Collectors.groupingBy(TaskDtos.TaskView::dueDate, TreeMap::new, Collectors.toList()));

        List<TaskDtos.CalendarDaySummary> result = new ArrayList<>();
        for (Map.Entry<LocalDate, List<TaskDtos.TaskView>> entry : grouped.entrySet()) {
            List<TaskDtos.TaskView> dayTasks = entry.getValue();
            int validTotal = (int) dayTasks.stream().filter(t -> !"CANCELLED".equals(t.status())).count();
            int done = (int) dayTasks.stream().filter(t -> "DONE".equals(t.status())).count();
            result.add(new TaskDtos.CalendarDaySummary(entry.getKey(), validTotal, done, dayTasks));
        }
        return result;
    }

    // ---- Task Checklist Operations ----

    public List<TaskDtos.TaskChecklistView> listChecklist(Long taskId) {
        Long userId = CurrentUserUtil.requireUserId();
        requireOwnedTask(taskId, userId);
        return checklistItemMapper.selectList(new LambdaQueryWrapper<TaskChecklistItem>()
                        .eq(TaskChecklistItem::getTaskId, taskId)
                        .eq(TaskChecklistItem::getUserId, userId)
                        .orderByAsc(TaskChecklistItem::getSortOrder, TaskChecklistItem::getId))
                .stream()
                .map(this::toChecklistView)
                .toList();
    }

    @Transactional
    public TaskDtos.TaskChecklistView addChecklistItem(Long taskId, TaskDtos.ChecklistItemRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        requireOwnedTask(taskId, userId);
        Long count = checklistItemMapper.selectCount(new LambdaQueryWrapper<TaskChecklistItem>()
                .eq(TaskChecklistItem::getTaskId, taskId)
                .eq(TaskChecklistItem::getUserId, userId));
        TaskChecklistItem item = new TaskChecklistItem();
        item.setTaskId(taskId);
        item.setUserId(userId);
        item.setItemName(req.itemName().trim());
        item.setLocationHint(req.locationHint() == null || req.locationHint().isBlank() ? null : req.locationHint().trim());
        item.setIsChecked(Boolean.TRUE.equals(req.isChecked()));
        item.setSortOrder(count == null ? 0 : count.intValue());
        item.setCreatedAt(LocalDateTime.now());
        checklistItemMapper.insert(item);
        return toChecklistView(item);
    }

    @Transactional
    public TaskDtos.TaskChecklistView updateChecklistItem(Long itemId, TaskDtos.ChecklistItemPatchRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        TaskChecklistItem item = checklistItemMapper.selectOne(new LambdaQueryWrapper<TaskChecklistItem>()
                .eq(TaskChecklistItem::getId, itemId)
                .eq(TaskChecklistItem::getUserId, userId));
        if (item == null) {
            throw BusinessException.notFound("必带清单项不存在");
        }
        if (req.itemName() != null && !req.itemName().isBlank()) {
            item.setItemName(req.itemName().trim());
        }
        if (req.locationHint() != null) {
            item.setLocationHint(req.locationHint().isBlank() ? null : req.locationHint().trim());
        }
        if (req.isChecked() != null) {
            item.setIsChecked(req.isChecked());
        }
        checklistItemMapper.update(null, new LambdaUpdateWrapper<TaskChecklistItem>()
                .eq(TaskChecklistItem::getId, itemId)
                .eq(TaskChecklistItem::getUserId, userId)
                .set(TaskChecklistItem::getItemName, item.getItemName())
                .set(TaskChecklistItem::getLocationHint, item.getLocationHint())
                .set(TaskChecklistItem::getIsChecked, item.getIsChecked()));
        return toChecklistView(item);
    }

    @Transactional
    public void deleteChecklistItem(Long itemId) {
        Long userId = CurrentUserUtil.requireUserId();
        TaskChecklistItem item = checklistItemMapper.selectOne(new LambdaQueryWrapper<TaskChecklistItem>()
                .eq(TaskChecklistItem::getId, itemId)
                .eq(TaskChecklistItem::getUserId, userId));
        if (item == null) {
            throw BusinessException.notFound("必带清单项不存在");
        }
        checklistItemMapper.deleteById(itemId);
    }

    @Transactional
    public List<TaskDtos.TaskChecklistView> applyTemplateToTask(Long taskId, Long templateId) {
        Long userId = CurrentUserUtil.requireUserId();
        requireOwnedTask(taskId, userId);
        List<TaskDtos.ChecklistTemplateItem> tplItems = templateService.getItemsForOwnedTemplate(templateId, userId);
        Long baseCount = checklistItemMapper.selectCount(new LambdaQueryWrapper<TaskChecklistItem>()
                .eq(TaskChecklistItem::getTaskId, taskId)
                .eq(TaskChecklistItem::getUserId, userId));
        int order = baseCount == null ? 0 : baseCount.intValue();
        LocalDateTime now = LocalDateTime.now();
        for (TaskDtos.ChecklistTemplateItem ti : tplItems) {
            TaskChecklistItem item = new TaskChecklistItem();
            item.setTaskId(taskId);
            item.setUserId(userId);
            item.setItemName(ti.itemName());
            item.setLocationHint(ti.locationHint());
            item.setIsChecked(false);
            item.setSortOrder(order++);
            item.setCreatedAt(now);
            checklistItemMapper.insert(item);
        }
        return listChecklist(taskId);
    }

    // ---- RFC 5545 .ics Calendar Export for Windows Calendar ----

    public String exportTaskIcs(Long taskId) {
        Long userId = CurrentUserUtil.requireUserId();
        Task task = requireOwnedTask(taskId, userId);
        List<TaskChecklistItem> checklist = checklistItemMapper.selectList(new LambdaQueryWrapper<TaskChecklistItem>()
                .eq(TaskChecklistItem::getTaskId, taskId)
                .eq(TaskChecklistItem::getUserId, userId)
                .orderByAsc(TaskChecklistItem::getSortOrder, TaskChecklistItem::getId));

        LocalDate eventDate = task.getDueDate() != null ? task.getDueDate() : LocalDate.now();
        DateTimeFormatter dateFmt = DateTimeFormatter.BASIC_ISO_DATE;
        String dtStamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").format(LocalDateTime.now(ZoneOffset.UTC));

        StringBuilder desc = new StringBuilder();
        if (task.getDescription() != null && !task.getDescription().isBlank()) {
            desc.append(task.getDescription().trim()).append("\n");
        }
        if (!checklist.isEmpty()) {
            desc.append("【行前/备考必带清单】\n");
            for (TaskChecklistItem it : checklist) {
                desc.append(Boolean.TRUE.equals(it.getIsChecked()) ? "[已完成] " : "[待核对] ")
                        .append(it.getItemName());
                if (it.getLocationHint() != null && !it.getLocationHint().isBlank()) {
                    desc.append("（存放位置：").append(it.getLocationHint()).append("）");
                }
                desc.append("\n");
            }
        }

        StringBuilder ics = new StringBuilder();
        ics.append("BEGIN:VCALENDAR\r\n");
        ics.append("VERSION:2.0\r\n");
        ics.append("PRODID:-//LifeOS//Personal Life Management System V1.0//CN\r\n");
        ics.append("CALSCALE:GREGORIAN\r\n");
        ics.append("BEGIN:VEVENT\r\n");
        ics.append("UID:lifeos-task-").append(task.getId()).append("@lifeos.local\r\n");
        ics.append("DTSTAMP:").append(dtStamp).append("\r\n");
        ics.append("DTSTART;VALUE=DATE:").append(eventDate.format(dateFmt)).append("\r\n");
        ics.append("DTEND;VALUE=DATE:").append(eventDate.plusDays(1).format(dateFmt)).append("\r\n");
        ics.append("SUMMARY:").append(escapeIcs(task.getTitle())).append("\r\n");
        if (!desc.isEmpty()) {
            ics.append("DESCRIPTION:").append(escapeIcs(desc.toString().trim())).append("\r\n");
        }
        ics.append("BEGIN:VALARM\r\n");
        ics.append("TRIGGER:-PT30M\r\n");
        ics.append("ACTION:DISPLAY\r\n");
        ics.append("DESCRIPTION:").append(escapeIcs("即将开始：" + task.getTitle())).append("\r\n");
        ics.append("END:VALARM\r\n");
        ics.append("END:VEVENT\r\n");
        ics.append("END:VCALENDAR\r\n");
        return ics.toString();
    }

    public List<TaskDtos.TaskView> enrichTasks(List<Task> tasks, Long userId, boolean includeChecklistItems) {
        if (tasks == null || tasks.isEmpty()) return Collections.emptyList();

        Map<Long, TaskCategory> catMap = categoryMapper.selectList(
                        new LambdaQueryWrapper<TaskCategory>().eq(TaskCategory::getUserId, userId))
                .stream().collect(Collectors.toMap(TaskCategory::getId, Function.identity(), (a, b) -> a));

        Set<Long> milestoneIds = tasks.stream().map(Task::getMilestoneId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, GoalMilestone> msMap = milestoneIds.isEmpty() ? Collections.emptyMap() :
                milestoneMapper.selectList(new LambdaQueryWrapper<GoalMilestone>()
                                .eq(GoalMilestone::getUserId, userId)
                                .in(GoalMilestone::getId, milestoneIds))
                        .stream().collect(Collectors.toMap(GoalMilestone::getId, Function.identity(), (a, b) -> a));

        Set<Long> goalIds = msMap.values().stream().map(GoalMilestone::getGoalId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Goal> goalMap = goalIds.isEmpty() ? Collections.emptyMap() :
                goalMapper.selectList(new LambdaQueryWrapper<Goal>()
                                .eq(Goal::getUserId, userId)
                                .in(Goal::getId, goalIds))
                        .stream().collect(Collectors.toMap(Goal::getId, Function.identity(), (a, b) -> a));

        List<Long> taskIds = tasks.stream().map(Task::getId).toList();
        Map<Long, List<TaskChecklistItem>> clMap = checklistItemMapper.selectList(
                        new LambdaQueryWrapper<TaskChecklistItem>()
                                .eq(TaskChecklistItem::getUserId, userId)
                                .in(TaskChecklistItem::getTaskId, taskIds)
                                .orderByAsc(TaskChecklistItem::getSortOrder, TaskChecklistItem::getId))
                .stream().collect(Collectors.groupingBy(TaskChecklistItem::getTaskId));

        return tasks.stream().map(t -> {
            TaskCategory cat = t.getCategoryId() == null ? null : catMap.get(t.getCategoryId());
            GoalMilestone ms = t.getMilestoneId() == null ? null : msMap.get(t.getMilestoneId());
            Goal g = (ms == null || ms.getGoalId() == null) ? null : goalMap.get(ms.getGoalId());
            List<TaskChecklistItem> items = clMap.getOrDefault(t.getId(), Collections.emptyList());
            int checked = (int) items.stream().filter(it -> Boolean.TRUE.equals(it.getIsChecked())).count();
            List<TaskDtos.TaskChecklistView> itemViews = includeChecklistItems
                    ? items.stream().map(this::toChecklistView).toList()
                    : Collections.emptyList();
            return new TaskDtos.TaskView(
                    t.getId(),
                    t.getCategoryId(),
                    cat == null ? null : cat.getName(),
                    cat == null ? null : cat.getColor(),
                    t.getMilestoneId(),
                    ms == null ? null : ms.getTitle(),
                    g == null ? null : g.getId(),
                    g == null ? null : g.getTitle(),
                    t.getTitle(),
                    t.getDescription(),
                    t.getPriority(),
                    t.getStatus(),
                    t.getStartDate(),
                    t.getDueDate(),
                    t.getEstimatedMin(),
                    t.getCompletedAt(),
                    t.getCreatedAt(),
                    t.getUpdatedAt(),
                    items.size(),
                    checked,
                    itemViews
            );
        }).toList();
    }

    private Task requireOwnedTask(Long id, Long userId) {
        Task task = taskMapper.selectOne(new LambdaQueryWrapper<Task>()
                .eq(Task::getId, id)
                .eq(Task::getUserId, userId));
        if (task == null) {
            throw BusinessException.notFound("任务不存在");
        }
        return task;
    }

    private void validateOwnedLinks(Long userId, Long categoryId, Long milestoneId) {
        if (categoryId != null) {
            Long cnt = categoryMapper.selectCount(new LambdaQueryWrapper<TaskCategory>()
                    .eq(TaskCategory::getId, categoryId)
                    .eq(TaskCategory::getUserId, userId));
            if (cnt == null || cnt == 0) {
                throw BusinessException.notFound("所选任务分类不存在");
            }
        }
        if (milestoneId != null) {
            Long cnt = milestoneMapper.selectCount(new LambdaQueryWrapper<GoalMilestone>()
                    .eq(GoalMilestone::getId, milestoneId)
                    .eq(GoalMilestone::getUserId, userId));
            if (cnt == null || cnt == 0) {
                throw BusinessException.notFound("所选阶段目标不存在");
            }
        }
    }

    private String normalizePriority(String raw) {
        if (raw == null || raw.isBlank()) return "MEDIUM";
        String val = raw.trim().toUpperCase(Locale.ROOT);
        if (!VALID_PRIORITIES.contains(val)) {
            throw BusinessException.badRequest("任务优先级仅支持 HIGH、MEDIUM、LOW");
        }
        return val;
    }

    private String normalizeStatus(String raw, String fallback) {
        if (raw == null || raw.isBlank()) {
            if (fallback != null) return fallback;
            throw BusinessException.badRequest("任务状态不能为空");
        }
        String val = raw.trim().toUpperCase(Locale.ROOT);
        if (!VALID_STATUSES.contains(val)) {
            throw BusinessException.badRequest("任务状态仅支持 TODO、IN_PROGRESS、DONE、CANCELLED");
        }
        return val;
    }

    private TaskDtos.TaskChecklistView toChecklistView(TaskChecklistItem it) {
        return new TaskDtos.TaskChecklistView(
                it.getId(),
                it.getTaskId(),
                it.getItemName(),
                it.getLocationHint(),
                Boolean.TRUE.equals(it.getIsChecked()),
                it.getSortOrder() == null ? 0 : it.getSortOrder()
        );
    }

    private String escapeIcs(String text) {
        return text.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n");
    }
}
