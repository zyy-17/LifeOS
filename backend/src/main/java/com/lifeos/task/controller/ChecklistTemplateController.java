package com.lifeos.task.controller;

import com.lifeos.common.ApiResponse;
import com.lifeos.task.dto.TaskDtos;
import com.lifeos.task.service.ChecklistTemplateService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/checklist-templates")
public class ChecklistTemplateController {
    private final ChecklistTemplateService templateService;

    public ChecklistTemplateController(ChecklistTemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping
    public ApiResponse<List<TaskDtos.ChecklistTemplateView>> list() {
        return ApiResponse.ok(templateService.list());
    }

    @PostMapping
    public ApiResponse<TaskDtos.ChecklistTemplateView> create(@Valid @RequestBody TaskDtos.ChecklistTemplateRequest req) {
        return ApiResponse.ok(templateService.create(req));
    }

    @PutMapping("/{id}")
    public ApiResponse<TaskDtos.ChecklistTemplateView> update(@PathVariable Long id, @Valid @RequestBody TaskDtos.ChecklistTemplateRequest req) {
        return ApiResponse.ok(templateService.update(id, req));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        templateService.delete(id);
        return ApiResponse.ok();
    }
}
