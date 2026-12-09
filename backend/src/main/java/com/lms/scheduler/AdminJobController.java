package com.lms.scheduler;

import com.lms.scheduler.MonthlyAccrualService.AccrualResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/** /api/admin/** is restricted to ADMIN in SecurityConfig (URL-based authorization). */
@Tag(name = "Admin")
@RestController
@RequestMapping("/api/admin/jobs")
public class AdminJobController {

    private final MonthlyAccrualService accrualService;
    private final JobRunRepository jobRuns;

    public AdminJobController(MonthlyAccrualService accrualService, JobRunRepository jobRuns) {
        this.accrualService = accrualService;
        this.jobRuns = jobRuns;
    }

    @Operation(summary = "Run this month's accrual now (safe to call repeatedly - idempotent)")
    @PostMapping("/monthly-accrual")
    public AccrualResult runAccrual() {
        return accrualService.runFor(accrualService.currentMonth());
    }

    @GetMapping("/monthly-accrual/last")
    public Map<String, Object> lastRun() {
        return jobRuns.findTopByJobNameOrderByRanAtDesc(MonthlyAccrualService.JOB_NAME)
                .<Map<String, Object>>map(r -> Map.of("period", r.getPeriod(), "ranAt", r.getRanAt(),
                        "details", r.getDetails() == null ? "" : r.getDetails()))
                .orElse(Map.of("period", "never", "ranAt", Instant.EPOCH, "details", ""));
    }
}
