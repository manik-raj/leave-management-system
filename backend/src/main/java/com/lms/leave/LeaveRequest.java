package com.lms.leave;

import com.lms.common.BaseEntity;
import com.lms.common.exception.BusinessException;
import com.lms.employee.Employee;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "leave_request")
public class LeaveRequest extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private LeaveType leaveType;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Column(nullable = false)
    private boolean halfDay;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal days;

    @Column(nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private LeaveStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approver_id")
    private Employee approver;

    @Column(length = 500)
    private String remarks;

    private Instant decidedAt;

    protected LeaveRequest() {
    }

    public LeaveRequest(Employee employee, LeaveType leaveType, LocalDate startDate, LocalDate endDate,
                        boolean halfDay, BigDecimal days, String reason) {
        this.employee = employee;
        this.leaveType = leaveType;
        this.startDate = startDate;
        this.endDate = endDate;
        this.halfDay = halfDay;
        this.days = days;
        this.reason = reason;
        this.status = LeaveStatus.PENDING;
    }

    /** The only way to change status: enforces the state machine in {@link LeaveStatus}. */
    public void transitionTo(LeaveStatus next) {
        if (!status.canTransitionTo(next)) {
            throw new BusinessException("INVALID_STATUS_TRANSITION",
                    "A leave that is " + status + " cannot be moved to " + next);
        }
        this.status = next;
    }

    public void recordDecision(Employee decidedBy, String remarks, Instant at) {
        this.approver = decidedBy;
        this.remarks = remarks;
        this.decidedAt = at;
    }

    public boolean belongsTo(Long employeeId) {
        return employee.getId().equals(employeeId);
    }

    public Employee getEmployee() {
        return employee;
    }

    public LeaveType getLeaveType() {
        return leaveType;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public boolean isHalfDay() {
        return halfDay;
    }

    public BigDecimal getDays() {
        return days;
    }

    public String getReason() {
        return reason;
    }

    public LeaveStatus getStatus() {
        return status;
    }

    public Employee getApprover() {
        return approver;
    }

    public String getRemarks() {
        return remarks;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }
}
