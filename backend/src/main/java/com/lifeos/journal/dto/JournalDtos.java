package com.lifeos.journal.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class JournalDtos {
    private JournalDtos() {}

    public record JournalRequest(
            @Size(max = 160, message = "标题不能超过 160 字")
            String title,
            String contentHtml,
            String gains,
            String shortcomings,
            String tomorrowPlan,
            String mood
    ) {}

    public record JournalView(
            Long id,
            LocalDate journalDate,
            String title,
            String contentHtml,
            String gains,
            String shortcomings,
            String tomorrowPlan,
            String mood,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}
}
