package com.lifeos.task.controller;

import com.lifeos.common.ApiResponse;
import com.lifeos.task.dto.TaskDtos;
import com.lifeos.task.entity.TaskCategory;
import com.lifeos.task.service.TaskCategoryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
public class TaskCategoryController {
    private final TaskCategoryService categoryService;

    public TaskCategoryController(TaskCategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public ApiResponse<List<TaskCategory>> list() {
        return ApiResponse.ok(categoryService.list());
    }

    @PostMapping
    public ApiResponse<TaskCategory> create(@Valid @RequestBody TaskDtos.CategoryRequest req) {
        return ApiResponse.ok(categoryService.create(req));
    }

    @PutMapping("/{id}")
    public ApiResponse<TaskCategory> update(@PathVariable Long id, @Valid @RequestBody TaskDtos.CategoryRequest req) {
        return ApiResponse.ok(categoryService.update(id, req));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return ApiResponse.ok();
    }
}
