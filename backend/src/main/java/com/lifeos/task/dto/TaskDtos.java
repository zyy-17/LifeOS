package com.lifeos.task.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class TaskDtos {
    private TaskDtos() {}

    public record CategoryRequest(
            @NotBlank(message = "分类名称不能为空")
            @Size(max = 40, message = "分类名称不能超过 40 字")
            String name,
            @Size(max = 20, message = "颜色格式过长")
            String color
    ) {}

    public record TaskRequest(
            @NotBlank(message = "任务名称不能为空")
            @Size(max = 160, message = "任务名称不能超过 160 字")
            String title,
            String description,
            Long categoryId,
            Long milestoneId,
            String priority,
            String status,
            LocalDate startDate,
            LocalDate dueDate,
            Integer estimatedMin
    ) {}

    public record StatusRequest(
            @NotBlank(message = "状态不能为空")
            String status
    ) {}

    public record PostponeRequest(
            List<Long> taskIds
    ) {}

    public record ChecklistItemRequest(
            @NotBlank(message = "必带物品名称不能为空")
            @Size(max = 120, message = "物品名称不能超过 120 字")
            String itemName,
            @Size(max = 160, message = "位置提示不能超过 160 字")
            String locationHint,
            Boolean isChecked
    ) {}

    public record ChecklistItemPatchRequest(
            @Size(max = 120, message = "物品名称不能超过 120 字")
            String itemName,
            @Size(max = 160, message = "位置提示不能超过 160 字")
            String locationHint,
            Boolean isChecked
    ) {}

    public record ChecklistTemplateItem(
            @NotBlank(message = "物品名称不能为空")
            String itemName,
            String locationHint
    ) {}

    public record ChecklistTemplateRequest(
            @NotBlank(message = "模板名称不能为空")
            @Size(max = 80, message = "模板名称不能超过 80 字")
            String name,
            @NotNull(message = "模板明细不能为空")
            List<ChecklistTemplateItem> items
    ) {}

    public record ChecklistTemplateView(
            Long id,
            String name,
            List<ChecklistTemplateItem> items,
            boolean isDefault,
            int sortOrder
    ) {}

    public record TaskChecklistView(
            Long id,
            Long taskId,
            String itemName,
            String locationHint,
            boolean isChecked,
            int sortOrder
    ) {}

    public record TaskView(
            Long id,
            Long categoryId,
            String categoryName,
            String categoryColor,
            Long milestoneId,
            String milestoneTitle,
            Long goalId,
            String goalTitle,
            String title,
            String description,
            String priority,
            String status,
            LocalDate startDate,
            LocalDate dueDate,
            Integer estimatedMin,
            LocalDateTime completedAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            int checklistTotal,
            int checklistChecked,
            List<TaskChecklistView> checklistItems
    ) {}

    public record CalendarDaySummary(
            LocalDate date,
            int total,
            int completed,
            List<TaskView> tasks
    ) {}
}
