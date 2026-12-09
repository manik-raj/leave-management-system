package com.lms.scheduler;

import com.lms.balance.BalanceService;
import com.lms.balance.TransactionType;
import com.lms.leave.LeaveType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;

/**
 * Credits 1 day of every monthly-accruing leave type (Earned, Casual, Sick - not Flexi)
 * to every active employee, once per month.
 *
 * <p><b>Idempotent</b>: the first statement inserts a (job, month) row protected by a UNIQUE constraint.
 * If the job runs again for the same month (app restart, manual trigger, a 2nd server instance), it either
 * sees the row and skips, or its insert fails and the whole transaction rolls back. Never double credit.
 */
@Service
public class MonthlyAccrualService {

    public static final String JOB_NAME = "MONTHLY_ACCRUAL";
    private static final Logger log = LoggerFactory.getLogger(MonthlyAccrualService.class);

    public record AccrualResult(String period, boolean executed, int employeesCredited, String message) {
    }

    private final JobRunRepository jobRuns;
    private final BalanceService balanceService;
    private final Clock clock;

    public MonthlyAccrualService(JobRunRepository jobRuns, BalanceService balanceService, Clock clock) {
        this.jobRuns = jobRuns;
        this.balanceService = balanceService;
        this.clock = clock;
    }

    @Transactional
    public AccrualResult runFor(YearMonth month) {
        String period = month.toString();
        if (jobRuns.existsByJobNameAndPeriod(JOB_NAME, period)) {
            return new AccrualResult(period, false, 0, "Accrual for " + period + " already done");
        }
        JobRun run = jobRuns.saveAndFlush(new JobRun(JOB_NAME, period, Instant.now(clock)));

        int credited = balanceService.creditAllActive(LeaveType.monthlyAccruing(), BigDecimal.ONE,
                TransactionType.MONTHLY_ACCRUAL, "Monthly accrual " + period);

        run.setDetails("Credited 1 day of " + LeaveType.monthlyAccruing() + " to " + credited + " employees");
        log.info("Monthly accrual {}: {}", period, run.getDetails());
        return new AccrualResult(period, true, credited, run.getDetails());
    }

    public YearMonth currentMonth() {
        return YearMonth.now(clock);
    }
}
