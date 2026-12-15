package com.lifeos.journal.controller;

import com.lifeos.common.ApiResponse;
import com.lifeos.journal.dto.JournalDtos;
import com.lifeos.journal.service.JournalService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/journals")
public class JournalController {
    private final JournalService journalService;

    public JournalController(JournalService journalService) {
        this.journalService = journalService;
    }

    @GetMapping
    public ApiResponse<List<JournalDtos.JournalView>> listByMonth(@RequestParam(required = false) String month) {
        return ApiResponse.ok(journalService.listByMonth(month));
    }

    @GetMapping("/{date}")
    public ApiResponse<JournalDtos.JournalView> getByDate(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ApiResponse.ok(journalService.getByDate(date));
    }

    @PutMapping("/{date}")
    public ApiResponse<JournalDtos.JournalView> upsertByDate(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Valid @RequestBody JournalDtos.JournalRequest req
    ) {
        return ApiResponse.ok(journalService.upsertByDate(date, req));
    }

    @DeleteMapping("/{date}")
    public ApiResponse<Void> deleteByDate(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        journalService.deleteByDate(date);
        return ApiResponse.ok();
    }
}
