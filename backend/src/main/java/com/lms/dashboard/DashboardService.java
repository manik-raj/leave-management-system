package com.lms.dashboard;

import com.lms.balance.BalanceService;
import com.lms.balance.dto.BalanceDtos.BalanceResponse;
import com.lms.employee.EmployeeRepository;
import com.lms.leave.LeaveRequest;
import com.lms.leave.LeaveRequestRepository;
import com.lms.leave.LeaveStatus;
import com.lms.leave.LeaveType;
import com.lms.leave.dto.LeaveDtos.LeaveResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final Set<LeaveStatus> TAKEN = EnumSet.of(LeaveStatus.APPROVED, LeaveStatus.CANCELLATION_PENDING);

    public record MonthlyUsage(String month, BigDecimal earned, BigDecimal casual, BigDecimal flexi, BigDecimal sick) {
    }

    public record TypeTotal(LeaveType leaveType, String displayName, BigDecimal days) {
    }

    public record EmployeeDashboard(List<BalanceResponse> balances, long pendingRequests, BigDecimal daysTakenThisYear,
                                    List<LeaveResponse> upcoming, List<MonthlyUsage> monthlyUsage) {
    }

    public record ManagerDashboard(long teamSize, long pendingApprovals, List<LeaveResponse> onLeaveToday,
                                   List<LeaveResponse> upcoming, List<TypeTotal> typeDistribution,
                                   BigDecimal teamDaysThisYear) {
    }

    private final BalanceService balanceService;
    private final LeaveRequestRepository leaves;
    private final EmployeeRepository employees;
    private final Clock clock;

    public DashboardService(BalanceService balanceService, LeaveRequestRepository leaves,
                            EmployeeRepository employees, Clock clock) {
        this.balanceService = balanceService;
        this.leaves = leaves;
        this.employees = employees;
        this.clock = clock;
    }

    public EmployeeDashboard employee(Long employeeId) {
        LocalDate today = LocalDate.now(clock);
        LocalDate yearStart = today.withDayOfYear(1);
        LocalDate yearEnd = today.withMonth(12).withDayOfMonth(31);

        List<LeaveRequest> thisYear = leaves.findEmployeeLeavesInRange(employeeId, TAKEN, yearStart, yearEnd);
        BigDecimal taken = thisYear.stream().map(LeaveRequest::getDays).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<LeaveResponse> upcoming = leaves.findEmployeeLeavesInRange(employeeId, LeaveStatus.ACTIVE, today,
                        today.plusMonths(6)).stream()
                .limit(5)
                .map(l -> LeaveResponse.from(l, today))
                .toList();

        return new EmployeeDashboard(
                balanceService.balancesOf(employeeId),
                leaves.countByEmployeeIdAndStatusIn(employeeId, LeaveStatus.AWAITING_DECISION),
                taken,
                upcoming,
                monthlyUsage(thisYear));
    }

    public ManagerDashboard manager(Long managerId) {
        LocalDate today = LocalDate.now(clock);
        LocalDate yearStart = today.withDayOfYear(1);
        LocalDate yearEnd = today.withMonth(12).withDayOfMonth(31);

        List<LeaveResponse> onLeaveToday = leaves.findTeamLeavesInRange(managerId, TAKEN, today, today).stream()
                .map(l -> LeaveResponse.from(l, today)).toList();
        List<LeaveResponse> upcoming = leaves.findTeamLeavesInRange(managerId, LeaveStatus.ACTIVE,
                        today.plusDays(1), today.plusDays(30)).stream()
                .limit(8)
                .map(l -> LeaveResponse.from(l, today)).toList();

        Map<LeaveType, BigDecimal> byType = new EnumMap<>(LeaveType.class);
        Arrays.stream(LeaveType.values()).forEach(t -> byType.put(t, BigDecimal.ZERO));
        for (LeaveRequest l : leaves.findTeamLeavesInRange(managerId, TAKEN, yearStart, yearEnd)) {
            byType.merge(l.getLeaveType(), l.getDays(), BigDecimal::add);
        }
        List<TypeTotal> distribution = byType.entrySet().stream()
                .map(e -> new TypeTotal(e.getKey(), e.getKey().getDisplayName(), e.getValue()))
                .toList();
        BigDecimal total = byType.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ManagerDashboard(
                employees.countByManagerId(managerId),
                leaves.countByEmployeeManagerIdAndStatusIn(managerId, LeaveStatus.AWAITING_DECISION),
                onLeaveToday, upcoming, distribution, total);
    }

    /** Days taken per month and type (a leave counts in the month it starts). */
    private static List<MonthlyUsage> monthlyUsage(List<LeaveRequest> leavesThisYear) {
        Map<Month, Map<LeaveType, BigDecimal>> grid = new EnumMap<>(Month.class);
        for (Month m : Month.values()) {
            Map<LeaveType, BigDecimal> row = new EnumMap<>(LeaveType.class);
            for (LeaveType t : LeaveType.values()) {
                row.put(t, BigDecimal.ZERO);
            }
            grid.put(m, row);
        }
        for (LeaveRequest l : leavesThisYear) {
            grid.get(l.getStartDate().getMonth()).merge(l.getLeaveType(), l.getDays(), BigDecimal::add);
        }
        List<MonthlyUsage> result = new ArrayList<>();
        grid.forEach((month, row) -> result.add(new MonthlyUsage(
                month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                row.get(LeaveType.EARNED), row.get(LeaveType.CASUAL), row.get(LeaveType.FLEXI), row.get(LeaveType.SICK))));
        return result;
    }
}
