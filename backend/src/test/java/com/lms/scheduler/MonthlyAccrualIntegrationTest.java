package com.lms.scheduler;

import com.lms.employee.Employee;
import com.lms.employee.Role;
import com.lms.leave.LeaveType;
import com.lms.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MonthlyAccrualIntegrationTest extends IntegrationTestBase {

    @Autowired
    MonthlyAccrualService accrual;

    @Test
    void creditsOneDayOfEachTypeExceptFlexi() {
        Employee e = createEmployee("alice", Role.EMPLOYEE, null, 0);

        var result = accrual.runFor(YearMonth.of(2026, 1));

        assertThat(result.executed()).isTrue();
        Map<LeaveType, BigDecimal> balances = balanceService.balancesOf(java.util.List.of(e.getId())).get(e.getId());
        assertThat(balances.get(LeaveType.EARNED)).isEqualByComparingTo("1");
        assertThat(balances.get(LeaveType.CASUAL)).isEqualByComparingTo("1");
        assertThat(balances.get(LeaveType.SICK)).isEqualByComparingTo("1");
        assertThat(balances.get(LeaveType.FLEXI)).isEqualByComparingTo("0");
    }

    @Test
    void runningTwiceForSameMonthCreditsOnlyOnce() {
        Employee e = createEmployee("alice", Role.EMPLOYEE, null, 0);

        accrual.runFor(YearMonth.of(2026, 2));
        var second = accrual.runFor(YearMonth.of(2026, 2));

        assertThat(second.executed()).isFalse();
        assertThat(balanceService.balancesOf(java.util.List.of(e.getId())).get(e.getId()).get(LeaveType.EARNED))
                .isEqualByComparingTo("1");
    }

    @Test
    void inactiveEmployeesAreSkipped() {
        Employee inactive = createEmployee("bob", Role.EMPLOYEE, null, 0);
        jdbc.update("UPDATE employee SET active = FALSE WHERE id = ?", inactive.getId());

        accrual.runFor(YearMonth.of(2026, 3));

        assertThat(balanceService.balancesOf(java.util.List.of(inactive.getId())).get(inactive.getId())
                .get(LeaveType.EARNED)).isEqualByComparingTo("0");
    }
}
