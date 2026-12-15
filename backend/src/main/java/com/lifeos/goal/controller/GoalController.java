package com.lifeos.goal.controller;

import com.lifeos.common.ApiResponse;
import com.lifeos.goal.dto.GoalDtos;
import com.lifeos.goal.service.GoalService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class GoalController {
    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping("/goals")
    public ApiResponse<List<GoalDtos.GoalView>> listGoals(@RequestParam(required = false) String status) {
        return ApiResponse.ok(goalService.list(status));
    }

    @GetMapping("/goals/{id}")
    public ApiResponse<GoalDtos.GoalView> getGoal(@PathVariable Long id) {
        return ApiResponse.ok(goalService.getDetail(id));
    }

    @PostMapping("/goals")
    public ApiResponse<GoalDtos.GoalView> createGoal(@Valid @RequestBody GoalDtos.GoalRequest req) {
        return ApiResponse.ok(goalService.createGoal(req));
    }

    @PutMapping("/goals/{id}")
    public ApiResponse<GoalDtos.GoalView> updateGoal(@PathVariable Long id, @Valid @RequestBody GoalDtos.GoalRequest req) {
        return ApiResponse.ok(goalService.updateGoal(id, req));
    }

    @DeleteMapping("/goals/{id}")
    public ApiResponse<Void> deleteGoal(@PathVariable Long id) {
        goalService.deleteGoal(id);
        return ApiResponse.ok();
    }

    @PostMapping("/goals/{goalId}/milestones")
    public ApiResponse<GoalDtos.MilestoneView> createMilestone(
            @PathVariable Long goalId,
            @Valid @RequestBody GoalDtos.MilestoneRequest req
    ) {
        return ApiResponse.ok(goalService.createMilestone(goalId, req));
    }

    @PutMapping("/goal-milestones/{id}")
    public ApiResponse<GoalDtos.MilestoneView> updateMilestone(
            @PathVariable Long id,
            @Valid @RequestBody GoalDtos.MilestoneRequest req
    ) {
        return ApiResponse.ok(goalService.updateMilestone(id, req));
    }

    @DeleteMapping("/goal-milestones/{id}")
    public ApiResponse<Void> deleteMilestone(@PathVariable Long id) {
        goalService.deleteMilestone(id);
        return ApiResponse.ok();
    }
}
