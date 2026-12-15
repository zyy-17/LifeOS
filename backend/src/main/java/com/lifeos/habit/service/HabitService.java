package com.lifeos.habit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lifeos.common.BusinessException;
import com.lifeos.habit.dto.HabitDtos;
import com.lifeos.habit.entity.Habit;
import com.lifeos.habit.entity.HabitRecord;
import com.lifeos.habit.mapper.HabitMapper;
import com.lifeos.habit.mapper.HabitRecordMapper;
import com.lifeos.security.CurrentUserUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class HabitService {
    private static final Set<String> VALID_FREQ = Set.of("DAILY", "WEEKDAYS", "CUSTOM");
    private static final Set<String> VALID_STATUS = Set.of("ACTIVE", "PAUSED");

    private final HabitMapper habitMapper;
    private final HabitRecordMapper recordMapper;

    public HabitService(HabitMapper habitMapper, HabitRecordMapper recordMapper) {
        this.habitMapper = habitMapper;
        this.recordMapper = recordMapper;
    }

    public List<HabitDtos.HabitView> list(String status) {
        Long userId = CurrentUserUtil.requireUserId();
        return listForUser(userId, status);
    }

    public List<HabitDtos.HabitView> listForUser(Long userId, String status) {
        LambdaQueryWrapper<Habit> qw = new LambdaQueryWrapper<Habit>()
                .eq(Habit::getUserId, userId)
                .isNull(Habit::getDeletedAt);
        if (status != null && !status.isBlank()) {
            qw.eq(Habit::getStatus, status.trim().toUpperCase(Locale.ROOT));
        }
        qw.orderByAsc(Habit::getStatus).orderByDesc(Habit::getCreatedAt);
        List<Habit> habits = habitMapper.selectList(qw);
        if (habits.isEmpty()) return Collections.emptyList();

        List<Long> ids = habits.stream().map(Habit::getId).toList();
        Map<Long, Set<LocalDate>> recordsByHabit = recordMapper.selectList(new LambdaQueryWrapper<HabitRecord>()
                        .eq(HabitRecord::getUserId, userId)
                        .in(HabitRecord::getHabitId, ids))
                .stream()
                .collect(Collectors.groupingBy(
                        HabitRecord::getHabitId,
                        Collectors.mapping(HabitRecord::getCheckinDate, Collectors.toSet())
                ));

        LocalDate today = LocalDate.now();
        return habits.stream()
                .map(h -> buildView(h, recordsByHabit.getOrDefault(h.getId(), Collections.emptySet()), today))
                .toList();
    }

    @Transactional
    public HabitDtos.HabitView create(HabitDtos.HabitRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        String freqType = normalizeFreqType(req.freqType());
        String freqDays = normalizeFreqDays(freqType, req.freqDays());
        LocalDateTime now = LocalDateTime.now();

        Habit h = new Habit();
        h.setUserId(userId);
        h.setName(req.name().trim());
        h.setDescription(req.description() == null ? null : req.description().trim());
        h.setCategory(req.category() == null ? null : req.category().trim());
        h.setIcon(req.icon() == null || req.icon().isBlank() ? "sparkles" : req.icon().trim());
        h.setColor(req.color() == null || req.color().isBlank() ? "#10B981" : req.color().trim());
        h.setFreqType(freqType);
        h.setFreqDays(freqDays);
        h.setDailyTarget(1);
        h.setStartDate(req.startDate() != null ? req.startDate() : LocalDate.now());
        h.setStatus("ACTIVE");
        h.setCreatedAt(now);
        h.setUpdatedAt(now);
        habitMapper.insert(h);
        return buildView(h, Collections.emptySet(), LocalDate.now());
    }

    @Transactional
    public HabitDtos.HabitView update(Long id, HabitDtos.HabitRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        Habit existing = requireOwnedActiveOrPaused(id, userId);
        String freqType = normalizeFreqType(req.freqType());
        String freqDays = normalizeFreqDays(freqType, req.freqDays());

        habitMapper.update(null, new LambdaUpdateWrapper<Habit>()
                .eq(Habit::getId, id)
                .eq(Habit::getUserId, userId)
                .set(Habit::getName, req.name().trim())
                .set(Habit::getDescription, req.description() == null ? null : req.description().trim())
                .set(Habit::getCategory, req.category() == null ? null : req.category().trim())
                .set(Habit::getIcon, req.icon() == null || req.icon().isBlank() ? existing.getIcon() : req.icon().trim())
                .set(Habit::getColor, req.color() == null || req.color().isBlank() ? existing.getColor() : req.color().trim())
                .set(Habit::getFreqType, freqType)
                .set(Habit::getFreqDays, freqDays)
                .set(Habit::getStartDate, req.startDate() != null ? req.startDate() : existing.getStartDate())
                .set(Habit::getUpdatedAt, LocalDateTime.now()));
        return getViewById(id, userId);
    }

    @Transactional
    public HabitDtos.HabitView updateStatus(Long id, String rawStatus) {
        Long userId = CurrentUserUtil.requireUserId();
        requireOwnedActiveOrPaused(id, userId);
        String status = rawStatus.trim().toUpperCase(Locale.ROOT);
        if (!VALID_STATUS.contains(status)) {
            throw BusinessException.badRequest("习惯状态仅支持 ACTIVE 或 PAUSED");
        }
        habitMapper.update(null, new LambdaUpdateWrapper<Habit>()
                .eq(Habit::getId, id)
                .eq(Habit::getUserId, userId)
                .set(Habit::getStatus, status)
                .set(Habit::getUpdatedAt, LocalDateTime.now()));
        return getViewById(id, userId);
    }

    @Transactional
    public void delete(Long id) {
        Long userId = CurrentUserUtil.requireUserId();
        requireOwnedActiveOrPaused(id, userId);
        // BR-15: 逻辑删除，保留历史打卡记录
        LocalDateTime now = LocalDateTime.now();
        habitMapper.update(null, new LambdaUpdateWrapper<Habit>()
                .eq(Habit::getId, id)
                .eq(Habit::getUserId, userId)
                .set(Habit::getDeletedAt, now)
                .set(Habit::getUpdatedAt, now));
    }

    @Transactional
    public HabitDtos.HabitView checkIn(Long id, LocalDate targetDate) {
        Long userId = CurrentUserUtil.requireUserId();
        Habit habit = requireOwnedActiveOrPaused(id, userId);
        if (!"ACTIVE".equals(habit.getStatus())) {
            throw BusinessException.unprocessable("已暂停的习惯无法打卡，请先恢复该习惯");
        }
        LocalDate date = targetDate != null ? targetDate : LocalDate.now();
        if (date.isAfter(LocalDate.now())) {
            throw BusinessException.badRequest("不能提前为未来日期打卡");
        }

        // BR-13: 同一习惯同一自然日最多存在一条打卡记录
        Long exists = recordMapper.selectCount(new LambdaQueryWrapper<HabitRecord>()
                .eq(HabitRecord::getHabitId, id)
                .eq(HabitRecord::getCheckinDate, date));
        if (exists != null && exists > 0) {
            throw BusinessException.conflict("该习惯在 " + date + " 已完成打卡，不能重复打卡");
        }

        HabitRecord rec = new HabitRecord();
        rec.setHabitId(id);
        rec.setUserId(userId);
        rec.setCheckinDate(date);
        rec.setCreatedAt(LocalDateTime.now());
        recordMapper.insert(rec);
        return getViewById(id, userId);
    }

    @Transactional
    public HabitDtos.HabitView undoCheckIn(Long id, LocalDate targetDate) {
        Long userId = CurrentUserUtil.requireUserId();
        requireOwnedActiveOrPaused(id, userId);
        LocalDate date = targetDate != null ? targetDate : LocalDate.now();
        recordMapper.delete(new LambdaQueryWrapper<HabitRecord>()
                .eq(HabitRecord::getHabitId, id)
                .eq(HabitRecord::getUserId, userId)
                .eq(HabitRecord::getCheckinDate, date));
        return getViewById(id, userId);
    }

    public List<LocalDate> getRecords(Long id, LocalDate start, LocalDate end) {
        Long userId = CurrentUserUtil.requireUserId();
        requireOwnedIncludingDeleted(id, userId);
        LambdaQueryWrapper<HabitRecord> qw = new LambdaQueryWrapper<HabitRecord>()
                .eq(HabitRecord::getHabitId, id)
                .eq(HabitRecord::getUserId, userId);
        if (start != null) qw.ge(HabitRecord::getCheckinDate, start);
        if (end != null) qw.le(HabitRecord::getCheckinDate, end);
        qw.orderByDesc(HabitRecord::getCheckinDate);
        return recordMapper.selectList(qw).stream().map(HabitRecord::getCheckinDate).toList();
    }

    public static boolean isScheduledOn(Habit h, LocalDate date) {
        if (h.getStartDate() != null && date.isBefore(h.getStartDate())) {
            return false;
        }
        String type = h.getFreqType() == null ? "DAILY" : h.getFreqType();
        int dow = date.getDayOfWeek().getValue(); // 1=Mon .. 7=Sun
        return switch (type) {
            case "WEEKDAYS" -> dow >= 1 && dow <= 5;
            case "CUSTOM" -> parseCustomDays(h.getFreqDays()).contains(dow);
            default -> true;
        };
    }

    public static int calculateCurrentStreak(Habit h, Set<LocalDate> dates, LocalDate today) {
        if (dates == null || dates.isEmpty()) return 0;
        LocalDate startLimit = h.getStartDate() != null ? h.getStartDate() : today.minusYears(2);
        LocalDate cursor = today;
        if (isScheduledOn(h, today) && !dates.contains(today)) {
            cursor = today.minusDays(1);
        }
        int streak = 0;
        int guard = 0;
        while (!cursor.isBefore(startLimit) && guard < 1095) {
            guard++;
            if (isScheduledOn(h, cursor)) {
                if (dates.contains(cursor)) {
                    streak++;
                } else {
                    break;
                }
            }
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    public static int countScheduledDays(Habit h, LocalDate start, LocalDate end) {
        if (end.isBefore(start)) return 0;
        LocalDate effectiveStart = (h.getStartDate() != null && h.getStartDate().isAfter(start)) ? h.getStartDate() : start;
        if (end.isBefore(effectiveStart)) return 0;
        int count = 0;
        for (LocalDate d = effectiveStart; !d.isAfter(end); d = d.plusDays(1)) {
            if (isScheduledOn(h, d)) count++;
        }
        return count;
    }

    private HabitDtos.HabitView buildView(Habit h, Set<LocalDate> dates, LocalDate today) {
        boolean scheduledToday = "ACTIVE".equals(h.getStatus()) && isScheduledOn(h, today);
        boolean checkedToday = dates.contains(today);
        int streak = calculateCurrentStreak(h, dates, today);

        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate monthStart = today.withDayOfMonth(1);
        int weekCount = (int) dates.stream().filter(d -> !d.isBefore(weekStart) && !d.isAfter(today)).count();
        int monthCount = (int) dates.stream().filter(d -> !d.isBefore(monthStart) && !d.isAfter(today)).count();
        int monthScheduled = countScheduledDays(h, monthStart, today);
        int monthRate = monthScheduled == 0 ? 0 : (int) Math.min(100, Math.round(monthCount * 100.0 / monthScheduled));

        LocalDate cutoff = today.minusDays(30);
        List<LocalDate> recent = dates.stream()
                .filter(d -> !d.isBefore(cutoff))
                .sorted(Comparator.reverseOrder())
                .toList();

        return new HabitDtos.HabitView(
                h.getId(), h.getName(), h.getDescription(), h.getCategory(),
                h.getIcon(), h.getColor(), h.getFreqType(), h.getFreqDays(),
                h.getDailyTarget() == null ? 1 : h.getDailyTarget(),
                h.getStartDate(), h.getStatus(),
                scheduledToday, checkedToday, streak, dates.size(),
                weekCount, monthCount, monthRate, recent
        );
    }

    private HabitDtos.HabitView getViewById(Long id, Long userId) {
        Habit h = requireOwnedActiveOrPaused(id, userId);
        Set<LocalDate> dates = recordMapper.selectList(new LambdaQueryWrapper<HabitRecord>()
                        .eq(HabitRecord::getHabitId, id)
                        .eq(HabitRecord::getUserId, userId))
                .stream().map(HabitRecord::getCheckinDate).collect(Collectors.toSet());
        return buildView(h, dates, LocalDate.now());
    }

    private Habit requireOwnedActiveOrPaused(Long id, Long userId) {
        Habit h = habitMapper.selectOne(new LambdaQueryWrapper<Habit>()
                .eq(Habit::getId, id)
                .eq(Habit::getUserId, userId)
                .isNull(Habit::getDeletedAt));
        if (h == null) throw BusinessException.notFound("习惯不存在");
        return h;
    }

    private Habit requireOwnedIncludingDeleted(Long id, Long userId) {
        Habit h = habitMapper.selectOne(new LambdaQueryWrapper<Habit>()
                .eq(Habit::getId, id)
                .eq(Habit::getUserId, userId));
        if (h == null) throw BusinessException.notFound("习惯不存在");
        return h;
    }

    private String normalizeFreqType(String raw) {
        if (raw == null || raw.isBlank()) return "DAILY";
        String v = raw.trim().toUpperCase(Locale.ROOT);
        if (!VALID_FREQ.contains(v)) {
            throw BusinessException.badRequest("频率类型仅支持 DAILY、WEEKDAYS、CUSTOM");
        }
        return v;
    }

    private String normalizeFreqDays(String freqType, String rawDays) {
        if (!"CUSTOM".equals(freqType)) return null;
        Set<Integer> parsed = parseCustomDays(rawDays);
        if (parsed.isEmpty()) {
            throw BusinessException.badRequest("自定义频率必须至少选择一个星期日（1~7）");
        }
        return parsed.stream().sorted().map(String::valueOf).collect(Collectors.joining(","));
    }

    private static Set<Integer> parseCustomDays(String raw) {
        if (raw == null || raw.isBlank()) return Collections.emptySet();
        Set<Integer> set = new HashSet<>();
        for (String part : raw.split(",")) {
            try {
                int v = Integer.parseInt(part.trim());
                if (v >= 1 && v <= 7) set.add(v);
            } catch (NumberFormatException ignored) {
            }
        }
        return set;
    }
}
