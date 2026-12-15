package com.lifeos.focus.controller;

import com.lifeos.common.ApiResponse;
import com.lifeos.common.PageResult;
import com.lifeos.focus.dto.FocusDtos;
import com.lifeos.focus.service.FocusService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/focus-records")
public class FocusController {
    private final FocusService focusService;

    public FocusController(FocusService focusService) {
        this.focusService = focusService;
    }

    @GetMapping("/active")
    public ApiResponse<FocusDtos.ActiveFocusResponse> getActive() {
        return ApiResponse.ok(focusService.getActive());
    }

    @PostMapping("/start")
    public ApiResponse<FocusDtos.FocusView> start(@Valid @RequestBody(required = false) FocusDtos.StartFocusRequest req) {
        return ApiResponse.ok(focusService.start(req));
    }

    @PostMapping("/{id}/pause")
    public ApiResponse<FocusDtos.FocusView> pause(@PathVariable Long id) {
        return ApiResponse.ok(focusService.pause(id));
    }

    @PostMapping("/{id}/resume")
    public ApiResponse<FocusDtos.FocusView> resume(@PathVariable Long id) {
        return ApiResponse.ok(focusService.resume(id));
    }

    @PostMapping("/{id}/complete")
    public ApiResponse<FocusDtos.FocusView> complete(@PathVariable Long id) {
        return ApiResponse.ok(focusService.complete(id));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<FocusDtos.FocusView> cancel(@PathVariable Long id) {
        return ApiResponse.ok(focusService.cancel(id));
    }

    @GetMapping
    public ApiResponse<PageResult<FocusDtos.FocusView>> history(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.ok(focusService.history(page, size));
    }
}
