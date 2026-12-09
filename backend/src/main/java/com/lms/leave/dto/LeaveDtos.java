package com.lms.leave.dto;

import com.lms.leave.LeaveRequest;
import com.lms.leave.LeaveStatus;
import com.lms.leave.LeaveType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class LeaveDtos {

    private LeaveDtos() {
    }

    public record ApplyLeaveRequest(
            @NotNull LeaveType leaveType,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            boolean halfDay,
            @NotBlank @Size(min = 3, max = 500) String reason) {
    }

    public record DecisionRequest(@Size(max = 500) String remarks) {
    }

    public record DayCountResponse(BigDecimal days) {
    }

    public record LeaveResponse(Long id, Long employeeId, String employeeName, String employeeDesignation,
                                LeaveType leaveType, LocalDate startDate, LocalDate endDate, boolean halfDay,
                                BigDecimal days, String reason, LeaveStatus status, String approverName,
                                String remarks, Instant decidedAt, Instant createdAt, boolean cancellable) {

        public static LeaveResponse from(LeaveRequest l, LocalDate today) {
            boolean cancellable = l.getStatus() == LeaveStatus.PENDING
                    || (l.getStatus() == LeaveStatus.APPROVED && l.getStartDate().isAfter(today));
            return new LeaveResponse(l.getId(), l.getEmployee().getId(), l.getEmployee().getFullName(),
                    l.getEmployee().getDesignation(), l.getLeaveType(), l.getStartDate(), l.getEndDate(),
                    l.isHalfDay(), l.getDays(), l.getReason(), l.getStatus(),
                    l.getApprover() == null ? null : l.getApprover().getFullName(),
                    l.getRemarks(), l.getDecidedAt(), l.getCreatedAt(), cancellable);
        }
    }
}
