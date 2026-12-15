package com.lifeos.task.controller;

import com.lifeos.common.ApiResponse;
import com.lifeos.common.PageResult;
import com.lifeos.task.dto.TaskDtos;
import com.lifeos.task.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {
    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public ApiResponse<PageResult<TaskDtos.TaskView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long milestoneId,
            @RequestParam(required = false) String dateScope,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.ok(taskService.list(keyword, status, priority, categoryId, milestoneId, dateScope, date, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<TaskDtos.TaskView> getById(@PathVariable Long id) {
        return ApiResponse.ok(taskService.getById(id));
    }

    @PostMapping
    public ApiResponse<TaskDtos.TaskView> create(@Valid @RequestBody TaskDtos.TaskRequest req) {
        return ApiResponse.ok(taskService.create(req));
    }

    @PutMapping("/{id}")
    public ApiResponse<TaskDtos.TaskView> update(@PathVariable Long id, @Valid @RequestBody TaskDtos.TaskRequest req) {
        return ApiResponse.ok(taskService.update(id, req));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<TaskDtos.TaskView> updateStatus(@PathVariable Long id, @Valid @RequestBody TaskDtos.StatusRequest req) {
        return ApiResponse.ok(taskService.updateStatus(id, req.status()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        taskService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/overdue/postpone-today")
    public ApiResponse<Map<String, Integer>> postponeOverdue(@RequestBody(required = false) TaskDtos.PostponeRequest req) {
        int updated = taskService.postponeOverdueToToday(req == null ? null : req.taskIds());
        return ApiResponse.ok(Map.of("updatedCount", updated));
    }

    @GetMapping("/calendar")
    public ApiResponse<List<TaskDtos.CalendarDaySummary>> calendar(@RequestParam(required = false) String month) {
        return ApiResponse.ok(taskService.getCalendar(month));
    }

    @GetMapping("/{id}/checklist")
    public ApiResponse<List<TaskDtos.TaskChecklistView>> listChecklist(@PathVariable Long id) {
        return ApiResponse.ok(taskService.listChecklist(id));
    }

    @PostMapping("/{id}/checklist")
    public ApiResponse<TaskDtos.TaskChecklistView> addChecklistItem(
            @PathVariable Long id,
            @Valid @RequestBody TaskDtos.ChecklistItemRequest req
    ) {
        return ApiResponse.ok(taskService.addChecklistItem(id, req));
    }

    @PatchMapping("/checklist/{itemId}")
    public ApiResponse<TaskDtos.TaskChecklistView> updateChecklistItem(
            @PathVariable Long itemId,
            @Valid @RequestBody TaskDtos.ChecklistItemPatchRequest req
    ) {
        return ApiResponse.ok(taskService.updateChecklistItem(itemId, req));
    }

    @DeleteMapping("/checklist/{itemId}")
    public ApiResponse<Void> deleteChecklistItem(@PathVariable Long itemId) {
        taskService.deleteChecklistItem(itemId);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/checklist/apply-template/{templateId}")
    public ApiResponse<List<TaskDtos.TaskChecklistView>> applyTemplate(
            @PathVariable Long id,
            @PathVariable Long templateId
    ) {
        return ApiResponse.ok(taskService.applyTemplateToTask(id, templateId));
    }

    @GetMapping(value = "/{id}/export.ics", produces = "text/calendar;charset=UTF-8")
    public ResponseEntity<byte[]> exportIcs(@PathVariable Long id) {
        String ics = taskService.exportTaskIcs(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"lifeos-task-" + id + ".ics\"")
                .contentType(new MediaType("text", "calendar", StandardCharsets.UTF_8))
                .body(ics.getBytes(StandardCharsets.UTF_8));
    }
}
