package com.lms.leave;

import com.lms.employee.Employee;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Domain event published when something happens to a leave request.
 * The leave logic doesn't know who listens (notifications today, e-mail/Slack tomorrow) -> loose coupling
 * (Observer pattern via Spring's ApplicationEventPublisher).
 */
public record LeaveEvent(Type type, Long leaveId, Long employeeId, String employeeName, Long managerId,
                         String actorName, LeaveType leaveType, LocalDate startDate, LocalDate endDate,
                         BigDecimal days, String remarks) {

    public enum Type {
        APPLIED, AUTO_APPROVED, APPROVED, REJECTED, CANCELLED,
        CANCELLATION_REQUESTED, CANCELLATION_APPROVED, CANCELLATION_REJECTED
    }

    public static LeaveEvent of(Type type, LeaveRequest leave, Employee actor) {
        Employee employee = leave.getEmployee();
        return new LeaveEvent(type, leave.getId(), employee.getId(), employee.getFullName(),
                employee.getManager() == null ? null : employee.getManager().getId(),
                actor.getFullName(), leave.getLeaveType(), leave.getStartDate(), leave.getEndDate(),
                leave.getDays(), leave.getRemarks());
    }
}
