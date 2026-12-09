package com.lms.leave;

import com.lms.balance.BalanceService;
import com.lms.balance.TransactionType;
import com.lms.common.PageResponse;
import com.lms.common.exception.BusinessException;
import com.lms.common.exception.NotFoundException;
import com.lms.employee.Employee;
import com.lms.employee.EmployeeRepository;
import com.lms.leave.dto.LeaveDtos.ApplyLeaveRequest;
import com.lms.leave.dto.LeaveDtos.LeaveResponse;
import com.lms.security.AccessPolicy;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Leave workflow. Every public method runs in ONE database transaction (@Transactional): the status change,
 * the balance change and the ledger entry either all commit or all roll back.
 *
 * <p>Balance rule: days are deducted when the leave is APPLIED and returned on REJECT or CANCEL.
 */
@Service
@Transactional
public class LeaveService {

    static final int MAX_RANGE_DAYS = 60;
    static final int MAX_DAYS_AHEAD = 365;

    private final LeaveRequestRepository leaves;
    private final EmployeeRepository employees;
    private final BalanceService balanceService;
    private final WorkingDayCalculator calculator;
    private final AccessPolicy accessPolicy;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public LeaveService(LeaveRequestRepository leaves, EmployeeRepository employees, BalanceService balanceService,
                        WorkingDayCalculator calculator, AccessPolicy accessPolicy,
                        ApplicationEventPublisher events, Clock clock) {
        this.leaves = leaves;
        this.employees = employees;
        this.balanceService = balanceService;
        this.calculator = calculator;
        this.accessPolicy = accessPolicy;
        this.events = events;
        this.clock = clock;
    }

    // ---------------------------------------------------------------- employee actions

    public LeaveResponse apply(Long employeeId, ApplyLeaveRequest request) {
        Employee employee = employee(employeeId);
        LocalDate today = today();
        validateDates(request.startDate(), request.endDate(), request.halfDay(), today);

        BigDecimal days = calculator.chargeableDays(request.startDate(), request.endDate(), request.halfDay());
        if (days.signum() == 0) {
            throw new BusinessException("NO_WORKING_DAYS",
                    "The selected dates fall on weekends/holidays only - no leave needed");
        }
        if (leaves.existsOverlapping(employeeId, request.startDate(), request.endDate(), LeaveStatus.ACTIVE)) {
            throw new BusinessException("OVERLAPPING_LEAVE", "You already have a leave request for these dates");
        }

        LeaveRequest leave = new LeaveRequest(employee, request.leaveType(), request.startDate(), request.endDate(),
                request.halfDay(), days, request.reason().trim());

        // The top of the hierarchy (no manager) has nobody to approve -> auto-approve.
        boolean autoApprove = employee.getManager() == null;
        if (autoApprove) {
            leave.transitionTo(LeaveStatus.APPROVED);
            leave.recordDecision(null, "Auto-approved (no reporting manager)", now());
        }
        leaves.save(leave);
        balanceService.debitForLeave(leave); // throws INSUFFICIENT_BALANCE -> whole transaction rolls back

        events.publishEvent(LeaveEvent.of(autoApprove ? LeaveEvent.Type.AUTO_APPROVED : LeaveEvent.Type.APPLIED,
                leave, employee));
        return LeaveResponse.from(leave, today);
    }

    /**
     * PENDING  -> CANCELLED (days returned immediately).
     * APPROVED -> CANCELLATION_PENDING (manager must approve), only before the leave starts.
     */
    public LeaveResponse cancel(Long employeeId, Long leaveId) {
        LeaveRequest leave = detailed(leaveId);
        if (!leave.belongsTo(employeeId)) {
            throw new AccessDeniedException("You can only cancel your own leave requests");
        }
        Employee employee = leave.getEmployee();
        LocalDate today = today();

        switch (leave.getStatus()) {
            case PENDING -> {
                leave.transitionTo(LeaveStatus.CANCELLED);
                leave.recordDecision(null, "Withdrawn by employee", now());
                balanceService.refundForLeave(leave, TransactionType.LEAVE_CANCELLED_REFUND, employee);
                events.publishEvent(LeaveEvent.of(LeaveEvent.Type.CANCELLED, leave, employee));
            }
            case APPROVED -> {
                if (!leave.getStartDate().isAfter(today)) {
                    throw new BusinessException("LEAVE_ALREADY_STARTED",
                            "An approved leave can only be cancelled before it starts");
                }
                if (employee.getManager() == null) {
                    leave.transitionTo(LeaveStatus.CANCELLED);
                    leave.recordDecision(null, "Cancelled (no reporting manager)", now());
                    balanceService.refundForLeave(leave, TransactionType.LEAVE_CANCELLED_REFUND, employee);
                    events.publishEvent(LeaveEvent.of(LeaveEvent.Type.CANCELLED, leave, employee));
                } else {
                    leave.transitionTo(LeaveStatus.CANCELLATION_PENDING);
                    events.publishEvent(LeaveEvent.of(LeaveEvent.Type.CANCELLATION_REQUESTED, leave, employee));
                }
            }
            default -> throw new BusinessException("INVALID_STATUS_TRANSITION",
                    "A leave that is " + leave.getStatus() + " cannot be cancelled");
        }
        return LeaveResponse.from(leave, today);
    }

    // ---------------------------------------------------------------- manager actions

    /** PENDING -> APPROVED, or CANCELLATION_PENDING -> CANCELLED (days returned). */
    public LeaveResponse approve(Long managerId, Long leaveId, String remarks) {
        Employee manager = employee(managerId);
        LeaveRequest leave = detailed(leaveId);
        accessPolicy.assertCanManage(manager, leave.getEmployee());

        switch (leave.getStatus()) {
            case PENDING -> {
                leave.transitionTo(LeaveStatus.APPROVED);
                leave.recordDecision(manager, clean(remarks), now());
                events.publishEvent(LeaveEvent.of(LeaveEvent.Type.APPROVED, leave, manager));
            }
            case CANCELLATION_PENDING -> {
                leave.transitionTo(LeaveStatus.CANCELLED);
                leave.recordDecision(manager, clean(remarks), now());
                balanceService.refundForLeave(leave, TransactionType.LEAVE_CANCELLED_REFUND, manager);
                events.publishEvent(LeaveEvent.of(LeaveEvent.Type.CANCELLATION_APPROVED, leave, manager));
            }
            default -> throw new BusinessException("INVALID_STATUS_TRANSITION",
                    "Only pending requests can be approved (this one is " + leave.getStatus() + ")");
        }
        return LeaveResponse.from(leave, today());
    }

    /** PENDING -> REJECTED (days returned), or CANCELLATION_PENDING -> APPROVED (leave stays). */
    public LeaveResponse reject(Long managerId, Long leaveId, String remarks) {
        Employee manager = employee(managerId);
        LeaveRequest leave = detailed(leaveId);
        accessPolicy.assertCanManage(manager, leave.getEmployee());
        if (remarks == null || remarks.isBlank()) {
            throw new BusinessException("REMARKS_REQUIRED", "Please give a reason when rejecting");
        }

        switch (leave.getStatus()) {
            case PENDING -> {
                leave.transitionTo(LeaveStatus.REJECTED);
                leave.recordDecision(manager, clean(remarks), now());
                balanceService.refundForLeave(leave, TransactionType.LEAVE_REJECTED_REFUND, manager);
                events.publishEvent(LeaveEvent.of(LeaveEvent.Type.REJECTED, leave, manager));
            }
            case CANCELLATION_PENDING -> {
                leave.transitionTo(LeaveStatus.APPROVED);
                leave.recordDecision(manager, clean(remarks), now());
                events.publishEvent(LeaveEvent.of(LeaveEvent.Type.CANCELLATION_REJECTED, leave, manager));
            }
            default -> throw new BusinessException("INVALID_STATUS_TRANSITION",
                    "Only pending requests can be rejected (this one is " + leave.getStatus() + ")");
        }
        return LeaveResponse.from(leave, today());
    }

    // ---------------------------------------------------------------- queries

    @Transactional(readOnly = true)
    public PageResponse<LeaveResponse> myLeaves(Long employeeId, LeaveStatus status, Pageable pageable) {
        LocalDate today = today();
        return PageResponse.of(leaves.findByEmployeeIdAndStatusIn(employeeId, statuses(status), pageable),
                l -> LeaveResponse.from(l, today));
    }

    /** Requests waiting for this manager: new applications and cancellation requests. */
    @Transactional(readOnly = true)
    public PageResponse<LeaveResponse> pendingApprovals(Long managerId, Pageable pageable) {
        LocalDate today = today();
        return PageResponse.of(leaves.findTeamLeaves(managerId, LeaveStatus.AWAITING_DECISION, pageable),
                l -> LeaveResponse.from(l, today));
    }

    @Transactional(readOnly = true)
    public PageResponse<LeaveResponse> teamLeaves(Long managerId, LeaveStatus status, Pageable pageable) {
        LocalDate today = today();
        return PageResponse.of(leaves.findTeamLeaves(managerId, statuses(status), pageable),
                l -> LeaveResponse.from(l, today));
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> teamCalendar(Long managerId, LocalDate from, LocalDate to) {
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > 100) {
            throw new IllegalArgumentException("Invalid calendar range");
        }
        LocalDate today = today();
        return leaves.findTeamLeavesInRange(managerId, LeaveStatus.ACTIVE, from, to).stream()
                .map(l -> LeaveResponse.from(l, today)).toList();
    }

    @Transactional(readOnly = true)
    public BigDecimal previewDays(LocalDate start, LocalDate end, boolean halfDay) {
        if (end.isBefore(start) || ChronoUnit.DAYS.between(start, end) > MAX_RANGE_DAYS) {
            return BigDecimal.ZERO;
        }
        return calculator.chargeableDays(start, end, halfDay);
    }

    // ---------------------------------------------------------------- helpers

    private void validateDates(LocalDate start, LocalDate end, boolean halfDay, LocalDate today) {
        if (end.isBefore(start)) {
            throw new BusinessException("INVALID_DATES", "End date cannot be before start date");
        }
        if (start.isBefore(today)) {
            throw new BusinessException("PAST_DATE", "Leave cannot start in the past");
        }
        if (start.isAfter(today.plusDays(MAX_DAYS_AHEAD))) {
            throw new BusinessException("TOO_FAR_AHEAD", "Leave can be planned at most one year ahead");
        }
        if (ChronoUnit.DAYS.between(start, end) + 1 > MAX_RANGE_DAYS) {
            throw new BusinessException("RANGE_TOO_LONG", "A single request can span at most " + MAX_RANGE_DAYS + " days");
        }
        if (halfDay && !start.equals(end)) {
            throw new BusinessException("INVALID_HALF_DAY", "A half-day leave must start and end on the same date");
        }
    }

    private static Collection<LeaveStatus> statuses(LeaveStatus status) {
        return status == null ? EnumSet.allOf(LeaveStatus.class) : Set.of(status);
    }

    private static String clean(String remarks) {
        return remarks == null || remarks.isBlank() ? null : remarks.trim();
    }

    private LeaveRequest detailed(Long id) {
        return leaves.findDetailedById(id).orElseThrow(() -> NotFoundException.of("Leave request", id));
    }

    private Employee employee(Long id) {
        return employees.findById(id).orElseThrow(() -> NotFoundException.of("Employee", id));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private Instant now() {
        return Instant.now(clock);
    }
}
