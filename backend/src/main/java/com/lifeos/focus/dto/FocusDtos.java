package com.lifeos.focus.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.LocalDateTime;

public final class FocusDtos {
    private FocusDtos() {}

    public record StartFocusRequest(
            Long taskId,
            @Min(value = 60, message = "计划专注时长至少 1 分钟（60 秒）")
            @Max(value = 10800, message = "计划专注时长不能超过 180 分钟")
            Integer plannedSec
    ) {}

    public record FocusView(
            Long id,
            Long taskId,
            String taskTitle,
            String status,
            int plannedSec,
            int accumulatedSec,
            int effectiveSec,
            int remainingSec,
            LocalDateTime startedAt,
            LocalDateTime lastResumedAt,
            LocalDateTime pausedAt,
            LocalDateTime endedAt,
            LocalDateTime serverTime
    ) {}

    public record ActiveFocusResponse(
            FocusView active,
            FocusView autoCompleted
    ) {}
}
