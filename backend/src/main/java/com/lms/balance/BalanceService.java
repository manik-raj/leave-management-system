package com.lms.balance;

import com.lms.balance.dto.BalanceDtos.BalanceResponse;
import com.lms.balance.dto.BalanceDtos.GrantBalanceRequest;
import com.lms.balance.dto.BalanceDtos.TransactionResponse;
import com.lms.common.PageResponse;
import com.lms.common.exception.BusinessException;
import com.lms.common.exception.NotFoundException;
import com.lms.employee.Employee;
import com.lms.employee.EmployeeRepository;
import com.lms.leave.LeaveRequest;
import com.lms.leave.LeaveType;
import com.lms.security.AccessPolicy;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The only class that changes leave balances. Every change updates the balance row AND appends a ledger
 * row in the same transaction, so balance and history can never disagree.
 */
@Service
@Transactional
public class BalanceService {

    private final LeaveBalanceRepository balances;
    private final BalanceTransactionRepository transactions;
    private final EmployeeRepository employees;
    private final AccessPolicy accessPolicy;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public BalanceService(LeaveBalanceRepository balances, BalanceTransactionRepository transactions,
                          EmployeeRepository employees, AccessPolicy accessPolicy,
                          ApplicationEventPublisher events, Clock clock) {
        this.balances = balances;
        this.transactions = transactions;
        this.employees = employees;
        this.accessPolicy = accessPolicy;
        this.events = events;
        this.clock = clock;
    }

    /** Creates a zero balance row for every leave type (called when an employee is created). */
    public void initialize(Employee employee) {
        for (LeaveType type : LeaveType.values()) {
            balances.save(new LeaveBalance(employee, type));
        }
    }

    public void debitForLeave(LeaveRequest leave) {
        LeaveBalance balance = load(leave.getEmployee(), leave.getLeaveType());
        balance.debit(leave.getDays());
        record(balance, leave.getDays().negate(), TransactionType.LEAVE_APPLIED,
                "Leave #%s applied".formatted(leave.getId()), leave, leave.getEmployee());
    }

    public void refundForLeave(LeaveRequest leave, TransactionType type, Employee performedBy) {
        LeaveBalance balance = load(leave.getEmployee(), leave.getLeaveType());
        balance.credit(leave.getDays());
        String what = type == TransactionType.LEAVE_REJECTED_REFUND ? "rejected" : "cancelled";
        record(balance, leave.getDays(), type, "Leave #%s %s - days returned".formatted(leave.getId(), what),
                leave, performedBy);
    }

    public void credit(Employee employee, LeaveType type, BigDecimal days, TransactionType txType,
                       String note, Employee performedBy) {
        LeaveBalance balance = load(employee, type);
        balance.credit(days);
        record(balance, days, txType, note, null, performedBy);
    }

    /** Manager adds days to a direct report's balance. */
    public BalanceResponse grant(Long actorId, GrantBalanceRequest request) {
        Employee actor = employee(actorId);
        Employee target = employee(request.employeeId());
        accessPolicy.assertCanManage(actor, target);
        if (request.days().remainder(new BigDecimal("0.5")).compareTo(BigDecimal.ZERO) != 0) {
            throw new BusinessException("INVALID_DAYS", "Days must be in steps of 0.5");
        }
        credit(target, request.leaveType(), request.days(), TransactionType.MANAGER_GRANT,
                request.reason().trim(), actor);
        events.publishEvent(new BalanceGrantedEvent(target.getId(), request.leaveType(), request.days(),
                actor.getFullName(), request.reason().trim()));
        return BalanceResponse.from(load(target, request.leaveType()));
    }

    /**
     * Credits {@code days} of every type to every active employee.
     * Loads all affected balances with ONE query and inserts the ledger rows in JDBC batches.
     */
    public int creditAllActive(Collection<LeaveType> types, BigDecimal days, TransactionType txType, String note) {
        List<LeaveBalance> all = balances.findActiveEmployeeBalances(types);
        Instant now = Instant.now(clock);
        List<BalanceTransaction> ledger = new ArrayList<>(all.size());
        for (LeaveBalance balance : all) {
            balance.credit(days);
            ledger.add(new BalanceTransaction(balance, days, txType, note, null, null, now));
        }
        transactions.saveAll(ledger);
        return (int) all.stream().map(b -> b.getEmployee().getId()).distinct().count();
    }

    @Transactional(readOnly = true)
    public List<BalanceResponse> balancesOf(Long employeeId) {
        return balances.findByEmployeeId(employeeId).stream()
                .sorted(Comparator.comparing(LeaveBalance::getLeaveType))
                .map(BalanceResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<Long, Map<LeaveType, BigDecimal>> balancesOf(Collection<Long> employeeIds) {
        Map<Long, Map<LeaveType, BigDecimal>> result = new HashMap<>();
        if (employeeIds.isEmpty()) {
            return result;
        }
        for (LeaveBalance b : balances.findByEmployeeIdIn(employeeIds)) {
            result.computeIfAbsent(b.getEmployee().getId(), id -> new EnumMap<>(LeaveType.class))
                    .put(b.getLeaveType(), b.getBalance());
        }
        return result;
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> transactionsOf(Long employeeId, Pageable pageable) {
        return PageResponse.of(transactions.findByEmployeeId(employeeId, pageable), TransactionResponse::from);
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> transactionsOf(Long actorId, Long employeeId, Pageable pageable) {
        accessPolicy.assertCanManage(employee(actorId), employee(employeeId));
        return transactionsOf(employeeId, pageable);
    }

    // ---------------------------------------------------------------------------------------------

    private LeaveBalance load(Employee employee, LeaveType type) {
        return balances.findByEmployeeIdAndLeaveType(employee.getId(), type)
                .orElseGet(() -> balances.save(new LeaveBalance(employee, type)));
    }

    private void record(LeaveBalance balance, BigDecimal amount, TransactionType type, String note,
                        LeaveRequest leave, Employee performedBy) {
        transactions.save(new BalanceTransaction(balance, amount, type, note, leave, performedBy, Instant.now(clock)));
    }

    private Employee employee(Long id) {
        return employees.findById(id).orElseThrow(() -> NotFoundException.of("Employee", id));
    }
}
