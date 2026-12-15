package com.lifeos.habit.controller;

import com.lifeos.common.ApiResponse;
import com.lifeos.habit.dto.HabitDtos;
import com.lifeos.habit.service.HabitService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/habits")
public class HabitController {
    private final HabitService habitService;

    public HabitController(HabitService habitService) {
        this.habitService = habitService;
    }

    @GetMapping
    public ApiResponse<List<HabitDtos.HabitView>> list(@RequestParam(required = false) String status) {
        return ApiResponse.ok(habitService.list(status));
    }

    @PostMapping
    public ApiResponse<HabitDtos.HabitView> create(@Valid @RequestBody HabitDtos.HabitRequest req) {
        return ApiResponse.ok(habitService.create(req));
    }

    @PutMapping("/{id}")
    public ApiResponse<HabitDtos.HabitView> update(@PathVariable Long id, @Valid @RequestBody HabitDtos.HabitRequest req) {
        return ApiResponse.ok(habitService.update(id, req));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<HabitDtos.HabitView> updateStatus(@PathVariable Long id, @Valid @RequestBody HabitDtos.HabitStatusRequest req) {
        return ApiResponse.ok(habitService.updateStatus(id, req.status()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        habitService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/check-in")
    public ApiResponse<HabitDtos.HabitView> checkIn(
            @PathVariable Long id,
            @RequestBody(required = false) HabitDtos.CheckInRequest req
    ) {
        return ApiResponse.ok(habitService.checkIn(id, req == null ? null : req.date()));
    }

    @DeleteMapping("/{id}/check-in")
    public ApiResponse<HabitDtos.HabitView> undoCheckIn(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ApiResponse.ok(habitService.undoCheckIn(id, date));
    }

    @GetMapping("/{id}/records")
    public ApiResponse<List<LocalDate>> records(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end
    ) {
        return ApiResponse.ok(habitService.getRecords(id, start, end));
    }
}
