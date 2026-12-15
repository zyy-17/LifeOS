package com.lifeos.goal.dto;

import com.lifeos.task.dto.TaskDtos;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class GoalDtos {
    private GoalDtos() {}

    public record GoalRequest(
            @NotBlank(message = "目标名称不能为空")
            @Size(max = 120, message = "目标名称不能超过 120 字")
            String title,
            String description,
            @Size(max = 40, message = "目标分类不能超过 40 字")
            String category,
            LocalDate startDate,
            LocalDate targetDate,
            String status,
            String priority
    ) {}

    public record MilestoneRequest(
            @NotBlank(message = "阶段名称不能为空")
            @Size(max = 120, message = "阶段名称不能超过 120 字")
            String title,
            String description,
            Integer sortOrder,
            LocalDate startDate,
            LocalDate dueDate,
            String status
    ) {}

    public record MilestoneView(
            Long id,
            Long goalId,
            String title,
            String description,
            int sortOrder,
            LocalDate startDate,
            LocalDate dueDate,
            String status,
            int totalValidTasks,
            int completedTasks,
            Integer progressPercent,
            List<TaskDtos.TaskView> tasks
    ) {}

    public record GoalView(
            Long id,
            String title,
            String description,
            String category,
            LocalDate startDate,
            LocalDate targetDate,
            String status,
            String priority,
            int milestoneCount,
            int emptyMilestoneCount,
            boolean hasEmptyMilestone,
            int totalValidTasks,
            int completedTasks,
            Integer progressPercent,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            List<MilestoneView> milestones
    ) {}
}
