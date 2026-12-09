package com.lms.balance;

import com.lms.common.exception.BusinessException;
import com.lms.employee.Employee;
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
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

/**
 * Current balance of one leave type for one employee.
 * {@code @Version} = optimistic locking: if two requests read balance=5 and both try to deduct,
 * the second UPDATE ... WHERE version=? matches 0 rows and fails, so the balance can't go wrong.
 */
@Entity
@Table(name = "leave_balance")
public class LeaveBalance {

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

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal balance = BigDecimal.ZERO;

    @Version
    private long version;

    protected LeaveBalance() {
    }

    public LeaveBalance(Employee employee, LeaveType leaveType) {
        this.employee = employee;
        this.leaveType = leaveType;
    }

    public void debit(BigDecimal days) {
        if (balance.compareTo(days) < 0) {
            throw new BusinessException("INSUFFICIENT_BALANCE",
                    "Insufficient " + leaveType.getDisplayName() + " balance: available " + balance.stripTrailingZeros().toPlainString()
                            + ", requested " + days.stripTrailingZeros().toPlainString());
        }
        balance = balance.subtract(days);
    }

    public void credit(BigDecimal days) {
        balance = balance.add(days);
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

    public BigDecimal getBalance() {
        return balance;
    }
}
