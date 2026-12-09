package com.lms.leave;

import com.lms.common.PageResponse;
import com.lms.leave.dto.LeaveDtos.ApplyLeaveRequest;
import com.lms.leave.dto.LeaveDtos.DayCountResponse;
import com.lms.leave.dto.LeaveDtos.DecisionRequest;
import com.lms.leave.dto.LeaveDtos.LeaveResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

import static com.lms.security.SecurityUtils.currentUserId;

/** Thin controller: HTTP concerns only (paths, status codes, validation). Rules live in LeaveService. */
@Tag(name = "Leaves")
@RestController
@RequestMapping("/api/leaves")
public class LeaveController {

    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    // ---- employee

    @Operation(summary = "Apply for leave (days are deducted immediately)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveResponse apply(@Valid @RequestBody ApplyLeaveRequest request) {
        return leaveService.apply(currentUserId(), request);
    }

    @Operation(summary = "My leave requests (paged, optional status filter)")
    @GetMapping("/my")
    public PageResponse<LeaveResponse> myLeaves(
            @RequestParam(required = false) LeaveStatus status,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return leaveService.myLeaves(currentUserId(), status, pageable);
    }

    @Operation(summary = "Cancel a pending leave, or request cancellation of an approved one")
    @PostMapping("/{id}/cancel")
    public LeaveResponse cancel(@PathVariable Long id) {
        return leaveService.cancel(currentUserId(), id);
    }

    @Operation(summary = "How many leave days a date range would cost")
    @GetMapping("/preview")
    public DayCountResponse preview(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
                                    @RequestParam(defaultValue = "false") boolean halfDay) {
        return new DayCountResponse(leaveService.previewDays(start, end, halfDay));
    }

    // ---- manager

    @Operation(summary = "Requests waiting for my decision")
    @GetMapping("/approvals")
    @PreAuthorize("hasRole('MANAGER')")
    public PageResponse<LeaveResponse> approvals(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return leaveService.pendingApprovals(currentUserId(), pageable);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('MANAGER')")
    public LeaveResponse approve(@PathVariable Long id, @Valid @RequestBody(required = false) DecisionRequest body) {
        return leaveService.approve(currentUserId(), id, body == null ? null : body.remarks());
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('MANAGER')")
    public LeaveResponse reject(@PathVariable Long id, @Valid @RequestBody DecisionRequest body) {
        return leaveService.reject(currentUserId(), id, body.remarks());
    }

    @Operation(summary = "Leave history of my direct reports")
    @GetMapping("/team")
    @PreAuthorize("hasRole('MANAGER')")
    public PageResponse<LeaveResponse> teamLeaves(
            @RequestParam(required = false) LeaveStatus status,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return leaveService.teamLeaves(currentUserId(), status, pageable);
    }

    @Operation(summary = "Team leaves overlapping a date range (calendar view)")
    @GetMapping("/team/calendar")
    @PreAuthorize("hasRole('MANAGER')")
    public List<LeaveResponse> teamCalendar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return leaveService.teamCalendar(currentUserId(), from, to);
    }
}
