package com.lifeos.focus.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lifeos.common.BusinessException;
import com.lifeos.common.PageResult;
import com.lifeos.focus.dto.FocusDtos;
import com.lifeos.focus.entity.FocusRecord;
import com.lifeos.focus.mapper.FocusRecordMapper;
import com.lifeos.security.CurrentUserUtil;
import com.lifeos.task.entity.Task;
import com.lifeos.task.mapper.TaskMapper;
import com.lifeos.user.entity.UserSetting;
import com.lifeos.user.mapper.UserSettingMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class FocusService {
    private static final int MIN_VALID_COMPLETE_SEC = 60;

    private final FocusRecordMapper focusMapper;
    private final TaskMapper taskMapper;
    private final UserSettingMapper userSettingMapper;

    public FocusService(FocusRecordMapper focusMapper, TaskMapper taskMapper, UserSettingMapper userSettingMapper) {
        this.focusMapper = focusMapper;
        this.taskMapper = taskMapper;
        this.userSettingMapper = userSettingMapper;
    }

    @Transactional
    public FocusDtos.ActiveFocusResponse getActive() {
        Long userId = CurrentUserUtil.requireUserId();
        LocalDateTime now = LocalDateTime.now();
        FocusRecord active = findActiveRecord(userId);
        if (active == null) {
            return new FocusDtos.ActiveFocusResponse(null, null);
        }
        if (settleIfExpired(active, now)) {
            return new FocusDtos.ActiveFocusResponse(null, toView(active, userId, now));
        }
        return new FocusDtos.ActiveFocusResponse(toView(active, userId, now), null);
    }

    @Transactional
    public void settleExpiredForUser(Long userId) {
        FocusRecord active = findActiveRecord(userId);
        if (active != null) {
            settleIfExpired(active, LocalDateTime.now());
        }
    }

    @Transactional
    public FocusDtos.FocusView start(FocusDtos.StartFocusRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        LocalDateTime now = LocalDateTime.now();

        // BR-16: 先检查已有活跃会话；若超时自动封顶结算，否则返回 409 防多开刷时长
        FocusRecord existing = findActiveRecord(userId);
        if (existing != null && !settleIfExpired(existing, now)) {
            throw BusinessException.conflict("已有正在进行的专注会话，请先完成或放弃后再开启新的专注");
        }

        Long taskId = req == null ? null : req.taskId();
        if (taskId != null) {
            Long cnt = taskMapper.selectCount(new LambdaQueryWrapper<Task>()
                    .eq(Task::getId, taskId)
                    .eq(Task::getUserId, userId));
            if (cnt == null || cnt == 0) {
                throw BusinessException.notFound("关联任务不存在");
            }
        }

        int plannedSec;
        if (req != null && req.plannedSec() != null) {
            plannedSec = req.plannedSec();
        } else {
            UserSetting setting = userSettingMapper.selectOne(new LambdaQueryWrapper<UserSetting>()
                    .eq(UserSetting::getUserId, userId));
            plannedSec = (setting != null && setting.getFocusDefaultMin() != null ? setting.getFocusDefaultMin() : 25) * 60;
        }

        FocusRecord record = new FocusRecord();
        record.setUserId(userId);
        record.setTaskId(taskId);
        record.setStatus("RUNNING");
        record.setPlannedSec(plannedSec);
        record.setAccumulatedSec(0);
        record.setStartedAt(now);
        record.setLastResumedAt(now);
        record.setCreatedAt(now);
        focusMapper.insert(record);
        return toView(record, userId, now);
    }

    @Transactional
    public FocusDtos.FocusView pause(Long id) {
        Long userId = CurrentUserUtil.requireUserId();
        LocalDateTime now = LocalDateTime.now();
        FocusRecord r = requireOwned(id, userId);
        if (!"RUNNING".equals(r.getStatus())) {
            throw BusinessException.unprocessable("仅运行中的专注会话可以暂停");
        }
        if (settleIfExpired(r, now)) {
            return toView(r, userId, now);
        }
        int effective = computeEffectiveSec(r, now);
        r.setStatus("PAUSED");
        r.setAccumulatedSec(effective);
        r.setPausedAt(now);
        r.setLastResumedAt(null);
        focusMapper.update(null, new LambdaUpdateWrapper<FocusRecord>()
                .eq(FocusRecord::getId, id)
                .eq(FocusRecord::getUserId, userId)
                .set(FocusRecord::getStatus, "PAUSED")
                .set(FocusRecord::getAccumulatedSec, effective)
                .set(FocusRecord::getPausedAt, now)
                .set(FocusRecord::getLastResumedAt, null));
        return toView(r, userId, now);
    }

    @Transactional
    public FocusDtos.FocusView resume(Long id) {
        Long userId = CurrentUserUtil.requireUserId();
        LocalDateTime now = LocalDateTime.now();
        FocusRecord r = requireOwned(id, userId);
        if (!"PAUSED".equals(r.getStatus())) {
            throw BusinessException.unprocessable("仅已暂停的专注会话可以恢复");
        }
        r.setStatus("RUNNING");
        r.setLastResumedAt(now);
        r.setPausedAt(null);
        focusMapper.update(null, new LambdaUpdateWrapper<FocusRecord>()
                .eq(FocusRecord::getId, id)
                .eq(FocusRecord::getUserId, userId)
                .set(FocusRecord::getStatus, "RUNNING")
                .set(FocusRecord::getLastResumedAt, now)
                .set(FocusRecord::getPausedAt, null));
        return toView(r, userId, now);
    }

    @Transactional
    public FocusDtos.FocusView complete(Long id) {
        Long userId = CurrentUserUtil.requireUserId();
        LocalDateTime now = LocalDateTime.now();
        FocusRecord r = requireOwned(id, userId);
        if ("COMPLETED".equals(r.getStatus())) {
            return toView(r, userId, now);
        }
        if (!"RUNNING".equals(r.getStatus()) && !"PAUSED".equals(r.getStatus())) {
            throw BusinessException.unprocessable("当前专注会话已结束，无法重复完成");
        }
        if (settleIfExpired(r, now)) {
            return toView(r, userId, now);
        }
        int effective = computeEffectiveSec(r, now);
        if (effective < MIN_VALID_COMPLETE_SEC) {
            throw BusinessException.unprocessable("有效专注不足 1 分钟（60 秒），无法记为有效完成，请继续专注或选择放弃");
        }
        r.setStatus("COMPLETED");
        r.setAccumulatedSec(effective);
        r.setEndedAt(now);
        r.setLastResumedAt(null);
        r.setPausedAt(null);
        focusMapper.update(null, new LambdaUpdateWrapper<FocusRecord>()
                .eq(FocusRecord::getId, id)
                .eq(FocusRecord::getUserId, userId)
                .set(FocusRecord::getStatus, "COMPLETED")
                .set(FocusRecord::getAccumulatedSec, effective)
                .set(FocusRecord::getEndedAt, now)
                .set(FocusRecord::getLastResumedAt, null)
                .set(FocusRecord::getPausedAt, null));
        return toView(r, userId, now);
    }

    @Transactional
    public FocusDtos.FocusView cancel(Long id) {
        Long userId = CurrentUserUtil.requireUserId();
        LocalDateTime now = LocalDateTime.now();
        FocusRecord r = requireOwned(id, userId);
        if (!"RUNNING".equals(r.getStatus()) && !"PAUSED".equals(r.getStatus())) {
            throw BusinessException.unprocessable("当前专注会话已结束，无法放弃");
        }
        int effective = computeEffectiveSec(r, now);
        r.setStatus("CANCELLED");
        r.setAccumulatedSec(effective);
        r.setEndedAt(now);
        r.setLastResumedAt(null);
        r.setPausedAt(null);
        focusMapper.update(null, new LambdaUpdateWrapper<FocusRecord>()
                .eq(FocusRecord::getId, id)
                .eq(FocusRecord::getUserId, userId)
                .set(FocusRecord::getStatus, "CANCELLED")
                .set(FocusRecord::getAccumulatedSec, effective)
                .set(FocusRecord::getEndedAt, now)
                .set(FocusRecord::getLastResumedAt, null)
                .set(FocusRecord::getPausedAt, null));
        return toView(r, userId, now);
    }

    @Transactional
    public PageResult<FocusDtos.FocusView> history(int page, int size) {
        Long userId = CurrentUserUtil.requireUserId();
        LocalDateTime now = LocalDateTime.now();
        settleExpiredForUser(userId);

        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<FocusRecord> p = focusMapper.selectPage(
                new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<FocusRecord>()
                        .eq(FocusRecord::getUserId, userId)
                        .orderByDesc(FocusRecord::getStartedAt, FocusRecord::getId)
        );
        List<FocusRecord> list = p.getRecords();
        Set<Long> taskIds = list.stream().map(FocusRecord::getTaskId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Task> taskMap = taskIds.isEmpty() ? Collections.emptyMap() :
                taskMapper.selectList(new LambdaQueryWrapper<Task>()
                                .eq(Task::getUserId, userId)
                                .in(Task::getId, taskIds))
                        .stream().collect(Collectors.toMap(Task::getId, Function.identity(), (a, b) -> a));

        List<FocusDtos.FocusView> views = list.stream()
                .map(r -> toViewWithTaskMap(r, taskMap, now))
                .toList();
        return new PageResult<>(views, p.getTotal(), p.getCurrent(), p.getSize());
    }

    private FocusRecord findActiveRecord(Long userId) {
        List<FocusRecord> actives = focusMapper.selectList(new LambdaQueryWrapper<FocusRecord>()
                .eq(FocusRecord::getUserId, userId)
                .in(FocusRecord::getStatus, List.of("RUNNING", "PAUSED"))
                .orderByDesc(FocusRecord::getStartedAt)
                .last("LIMIT 1"));
        return actives.isEmpty() ? null : actives.get(0);
    }

    /**
     * BR-19: 若运行中会话已超预设时长，自动按 plannedSec 封顶结算为 COMPLETED。
     */
    private boolean settleIfExpired(FocusRecord r, LocalDateTime now) {
        if (!"RUNNING".equals(r.getStatus()) || r.getLastResumedAt() == null) {
            return false;
        }
        long runningDelta = Math.max(0L, Duration.between(r.getLastResumedAt(), now).getSeconds());
        int prevAcc = r.getAccumulatedSec() == null ? 0 : r.getAccumulatedSec();
        if (prevAcc + runningDelta >= r.getPlannedSec()) {
            long remainAtResume = Math.max(0L, (long) r.getPlannedSec() - prevAcc);
            LocalDateTime cappedEnd = r.getLastResumedAt().plusSeconds(remainAtResume);
            r.setStatus("COMPLETED");
            r.setAccumulatedSec(r.getPlannedSec());
            r.setEndedAt(cappedEnd);
            r.setLastResumedAt(null);
            r.setPausedAt(null);
            focusMapper.update(null, new LambdaUpdateWrapper<FocusRecord>()
                    .eq(FocusRecord::getId, r.getId())
                    .eq(FocusRecord::getUserId, r.getUserId())
                    .set(FocusRecord::getStatus, "COMPLETED")
                    .set(FocusRecord::getAccumulatedSec, r.getPlannedSec())
                    .set(FocusRecord::getEndedAt, cappedEnd)
                    .set(FocusRecord::getLastResumedAt, null)
                    .set(FocusRecord::getPausedAt, null));
            return true;
        }
        return false;
    }

    private int computeEffectiveSec(FocusRecord r, LocalDateTime now) {
        int base = r.getAccumulatedSec() == null ? 0 : r.getAccumulatedSec();
        if ("RUNNING".equals(r.getStatus()) && r.getLastResumedAt() != null) {
            long delta = Math.max(0L, Duration.between(r.getLastResumedAt(), now).getSeconds());
            return (int) Math.min(r.getPlannedSec(), base + delta);
        }
        return Math.min(r.getPlannedSec(), base);
    }

    private FocusRecord requireOwned(Long id, Long userId) {
        FocusRecord r = focusMapper.selectOne(new LambdaQueryWrapper<FocusRecord>()
                .eq(FocusRecord::getId, id)
                .eq(FocusRecord::getUserId, userId));
        if (r == null) {
            throw BusinessException.notFound("专注记录不存在");
        }
        return r;
    }

    private FocusDtos.FocusView toView(FocusRecord r, Long userId, LocalDateTime now) {
        Map<Long, Task> map = Collections.emptyMap();
        if (r.getTaskId() != null) {
            Task t = taskMapper.selectOne(new LambdaQueryWrapper<Task>()
                    .eq(Task::getId, r.getTaskId())
                    .eq(Task::getUserId, userId));
            if (t != null) map = Map.of(t.getId(), t);
        }
        return toViewWithTaskMap(r, map, now);
    }

    private FocusDtos.FocusView toViewWithTaskMap(FocusRecord r, Map<Long, Task> taskMap, LocalDateTime now) {
        int eff = computeEffectiveSec(r, now);
        int rem = Math.max(0, r.getPlannedSec() - eff);
        Task t = r.getTaskId() == null ? null : taskMap.get(r.getTaskId());
        return new FocusDtos.FocusView(
                r.getId(),
                r.getTaskId(),
                t == null ? null : t.getTitle(),
                r.getStatus(),
                r.getPlannedSec(),
                r.getAccumulatedSec() == null ? 0 : r.getAccumulatedSec(),
                eff,
                rem,
                r.getStartedAt(),
                r.getLastResumedAt(),
                r.getPausedAt(),
                r.getEndedAt(),
                now
        );
    }
}
