package com.lifeos.habit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public final class HabitDtos {
    private HabitDtos() {}

    public record HabitRequest(
            @NotBlank(message = "习惯名称不能为空")
            @Size(max = 80, message = "习惯名称不能超过 80 字")
            String name,
            @Size(max = 300, message = "描述不能超过 300 字")
            String description,
            @Size(max = 40, message = "分类不能超过 40 字")
            String category,
            String icon,
            String color,
            String freqType,
            String freqDays,
            LocalDate startDate
    ) {}

    public record HabitStatusRequest(
            @NotBlank(message = "状态不能为空")
            String status
    ) {}

    public record CheckInRequest(
            LocalDate date
    ) {}

    public record HabitView(
            Long id,
            String name,
            String description,
            String category,
            String icon,
            String color,
            String freqType,
            String freqDays,
            int dailyTarget,
            LocalDate startDate,
            String status,
            boolean scheduledToday,
            boolean checkedToday,
            int currentStreak,
            int totalCheckins,
            int weekCheckins,
            int monthCheckins,
            int monthCompletionRate,
            List<LocalDate> recentDates
    ) {}
}
