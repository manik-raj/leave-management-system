package com.lms.config;

import com.lms.balance.BalanceService;
import com.lms.balance.TransactionType;
import com.lms.employee.Employee;
import com.lms.employee.EmployeeRepository;
import com.lms.employee.Role;
import com.lms.leave.LeaveEvent;
import com.lms.leave.LeaveRequest;
import com.lms.leave.LeaveRequestRepository;
import com.lms.leave.LeaveStatus;
import com.lms.leave.LeaveType;
import com.lms.leave.WorkingDayCalculator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Seeds a demo organisation on first start (empty database only). Disable with LMS_SEED=false.
 *
 * <pre>
 * Aarav Sharma (ADMIN, CEO)          admin  / Admin@123
 * ├── Priya Patel (MANAGER)          priya  / Password@123
 * │   ├── Karan Mehta (MANAGER)      karan  / Password@123
 * │   │   └── Ananya Das             ananya / Password@123
 * │   ├── Neha Gupta                 neha   / Password@123
 * │   └── Arjun Reddy                arjun  / Password@123
 * └── Rahul Verma (MANAGER)          rahul  / Password@123
 *     ├── Sneha Iyer                 sneha  / Password@123
 *     └── Vikram Singh               vikram / Password@123
 * </pre>
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final Map<LeaveType, BigDecimal> OPENING = Map.of(
            LeaveType.EARNED, new BigDecimal("12"), LeaveType.CASUAL, new BigDecimal("6"),
            LeaveType.FLEXI, new BigDecimal("2"), LeaveType.SICK, new BigDecimal("6"));

    private final EmployeeRepository employees;
    private final LeaveRequestRepository leaves;
    private final BalanceService balanceService;
    private final WorkingDayCalculator calculator;
    private final PasswordEncoder encoder;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public DataSeeder(EmployeeRepository employees, LeaveRequestRepository leaves, BalanceService balanceService,
                      WorkingDayCalculator calculator, PasswordEncoder encoder,
                      ApplicationEventPublisher events, Clock clock) {
        this.employees = employees;
        this.leaves = leaves;
        this.balanceService = balanceService;
        this.calculator = calculator;
        this.encoder = encoder;
        this.events = events;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (employees.count() > 0) {
            return;
        }
        log.info("Seeding demo organisation...");
        String pw = encoder.encode("Password@123");
        LocalDate today = LocalDate.now(clock);

        Employee admin = person("Aarav Sharma", "admin", encoder.encode("Admin@123"), Role.ADMIN, "Chief Executive Officer", null, today.minusYears(6));
        Employee priya = person("Priya Patel", "priya", pw, Role.MANAGER, "Engineering Manager", admin, today.minusYears(4));
        Employee rahul = person("Rahul Verma", "rahul", pw, Role.MANAGER, "Design Manager", admin, today.minusYears(3));
        Employee karan = person("Karan Mehta", "karan", pw, Role.MANAGER, "Tech Lead", priya, today.minusYears(2));
        Employee neha = person("Neha Gupta", "neha", pw, Role.EMPLOYEE, "Software Engineer", priya, today.minusYears(1));
        Employee arjun = person("Arjun Reddy", "arjun", pw, Role.EMPLOYEE, "Software Engineer", priya, today.minusMonths(8));
        Employee ananya = person("Ananya Das", "ananya", pw, Role.EMPLOYEE, "Frontend Developer", karan, today.minusMonths(5));
        Employee sneha = person("Sneha Iyer", "sneha", pw, Role.EMPLOYEE, "Product Designer", rahul, today.minusMonths(10));
        Employee vikram = person("Vikram Singh", "vikram", pw, Role.EMPLOYEE, "UX Researcher", rahul, today.minusMonths(3));

        // Leaves in every status, positioned relative to today so the demo always looks "live".
        leave(neha, LeaveType.EARNED, workday(today.minusDays(24)), 2, "Family function", LeaveStatus.APPROVED, priya, "Enjoy!");
        leave(neha, LeaveType.CASUAL, workday(today.plusDays(7)), 2, "Personal errands", LeaveStatus.PENDING, null, null);
        leave(arjun, LeaveType.SICK, workday(today.plusDays(2)), 1, "Doctor appointment", LeaveStatus.PENDING, null, null);
        leave(arjun, LeaveType.CASUAL, workday(today.minusDays(40)), 1, "Bank work", LeaveStatus.APPROVED, priya, null);
        leave(karan, LeaveType.EARNED, workday(today.plusDays(14)), 3, "Vacation to Goa", LeaveStatus.APPROVED, priya, "Have fun");
        leave(ananya, LeaveType.EARNED, workday(today.plusDays(10)), 2, "Trip with friends", LeaveStatus.CANCELLATION_PENDING, karan, "Approved");
        leave(sneha, LeaveType.CASUAL, workday(today.minusDays(12)), 1, "Short break", LeaveStatus.REJECTED, rahul, "Client demo that day, sorry");
        leave(sneha, LeaveType.FLEXI, workday(today.minusDays(60)), 1, "Festival", LeaveStatus.APPROVED, rahul, null);
        leave(vikram, LeaveType.SICK, workday(today.minusDays(1)), 2, "Fever", LeaveStatus.APPROVED, rahul, "Get well soon");
        leave(priya, LeaveType.FLEXI, workday(today.minusDays(30)), 1, "Pongal", LeaveStatus.APPROVED, admin, null);

        log.info("Demo data ready. Log in as admin/Admin@123, priya/Password@123 or neha/Password@123");
    }

    private Employee person(String name, String username, String hash, Role role, String designation,
                            Employee manager, LocalDate joined) {
        Employee e = employees.save(new Employee(name, username + "@acme.test", username, hash, role, designation,
                manager, joined));
        balanceService.initialize(e);
        OPENING.forEach((type, days) ->
                balanceService.credit(e, type, days, TransactionType.OPENING_BALANCE, "Opening balance", null));
        return e;
    }

    private void leave(Employee employee, LeaveType type, LocalDate start, int workingDays, String reason,
                       LeaveStatus status, Employee decidedBy, String remarks) {
        LocalDate end = start;
        while (calculator.chargeableDays(start, end, false).intValue() < workingDays) {
            end = end.plusDays(1);
        }
        BigDecimal days = calculator.chargeableDays(start, end, false);
        LeaveRequest leave = leaves.save(new LeaveRequest(employee, type, start, end, false, days, reason));
        balanceService.debitForLeave(leave);

        Instant decidedAt = Instant.now(clock).minus(1, ChronoUnit.DAYS);
        switch (status) {
            case PENDING -> events.publishEvent(LeaveEvent.of(LeaveEvent.Type.APPLIED, leave, employee));
            case APPROVED -> {
                leave.transitionTo(LeaveStatus.APPROVED);
                leave.recordDecision(decidedBy, remarks, decidedAt);
            }
            case CANCELLATION_PENDING -> {
                leave.transitionTo(LeaveStatus.APPROVED);
                leave.recordDecision(decidedBy, remarks, decidedAt);
                leave.transitionTo(LeaveStatus.CANCELLATION_PENDING);
                events.publishEvent(LeaveEvent.of(LeaveEvent.Type.CANCELLATION_REQUESTED, leave, employee));
            }
            case REJECTED -> {
                leave.transitionTo(LeaveStatus.REJECTED);
                leave.recordDecision(decidedBy, remarks, decidedAt);
                balanceService.refundForLeave(leave, TransactionType.LEAVE_REJECTED_REFUND, decidedBy);
                events.publishEvent(LeaveEvent.of(LeaveEvent.Type.REJECTED, leave, decidedBy));
            }
            default -> throw new IllegalArgumentException("Unsupported seed status " + status);
        }
    }

    private static LocalDate workday(LocalDate date) {
        LocalDate d = date;
        while (WorkingDayCalculator.isWeekend(d)) {
            d = d.plusDays(1);
        }
        return d;
    }
}
