package com.lms.balance;

import com.lms.employee.Employee;
import com.lms.leave.LeaveRequest;
import com.lms.leave.LeaveType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

/** Immutable ledger row: one per balance change. Never updated or deleted. */
@Entity
@Table(name = "balance_transaction")
public class BalanceTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private LeaveType leaveType;

    /** Positive = credit, negative = debit. */
    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal amount;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal balanceAfter;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private TransactionType type;

    @Column(length = 300)
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "leave_request_id")
    private LeaveRequest leaveRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performed_by_id")
    private Employee performedBy;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected BalanceTransaction() {
    }

    public BalanceTransaction(LeaveBalance balance, BigDecimal amount, TransactionType type, String note,
                              LeaveRequest leaveRequest, Employee performedBy, Instant createdAt) {
        this.employee = balance.getEmployee();
        this.leaveType = balance.getLeaveType();
        this.amount = amount;
        this.balanceAfter = balance.getBalance();
        this.type = type;
        this.note = note;
        this.leaveRequest = leaveRequest;
        this.performedBy = performedBy;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public LeaveType getLeaveType() {
        return leaveType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public TransactionType getType() {
        return type;
    }

    public String getNote() {
        return note;
    }

    public LeaveRequest getLeaveRequest() {
        return leaveRequest;
    }

    public Employee getPerformedBy() {
        return performedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
