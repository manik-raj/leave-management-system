package com.lms.notification;

import com.lms.balance.BalanceGrantedEvent;
import com.lms.employee.EmployeeRepository;
import com.lms.leave.LeaveEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

/**
 * Turns domain events into in-app notifications.
 * <ul>
 *   <li>{@code AFTER_COMMIT}: only notify if the leave change really committed (no "approved!" message
 *       for a transaction that rolled back).</li>
 *   <li>{@code REQUIRES_NEW}: after commit the original transaction is finished, so writing the
 *       notification needs its own new transaction.</li>
 * </ul>
 */
@Component
public class NotificationListener {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM");

    private final NotificationRepository notifications;
    private final EmployeeRepository employees;
    private final Clock clock;

    public NotificationListener(NotificationRepository notifications, EmployeeRepository employees, Clock clock) {
        this.notifications = notifications;
        this.employees = employees;
        this.clock = clock;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onLeaveEvent(LeaveEvent e) {
        String period = describe(e);
        switch (e.type()) {
            case APPLIED -> toManager(e, "New leave request",
                    e.employeeName() + " applied for " + period, "/manager/approvals");
            case CANCELLATION_REQUESTED -> toManager(e, "Cancellation request",
                    e.employeeName() + " wants to cancel their approved leave (" + period + ")", "/manager/approvals");
            case APPROVED -> toEmployee(e, "Leave approved ✅",
                    e.actorName() + " approved your " + period + withRemarks(e));
            case REJECTED -> toEmployee(e, "Leave rejected",
                    e.actorName() + " rejected your " + period + withRemarks(e) + ". Days returned to your balance.");
            case CANCELLATION_APPROVED -> toEmployee(e, "Cancellation approved",
                    "Your " + period + " is cancelled and the days are back in your balance");
            case CANCELLATION_REJECTED -> toEmployee(e, "Cancellation declined",
                    e.actorName() + " declined cancelling your " + period + withRemarks(e));
            case AUTO_APPROVED, CANCELLED -> {
                // the employee did it themselves; nothing to tell
            }
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onBalanceGranted(BalanceGrantedEvent e) {
        save(e.employeeId(), "Leave balance added",
                e.grantedBy() + " added " + plain(e.days()) + " day(s) of " + e.leaveType().getDisplayName()
                        + ": " + e.reason(), "/balances");
    }

    private void toManager(LeaveEvent e, String title, String message, String link) {
        if (e.managerId() != null) {
            save(e.managerId(), title, message, link);
        }
    }

    private void toEmployee(LeaveEvent e, String title, String message) {
        save(e.employeeId(), title, message, "/leaves");
    }

    private void save(Long recipientId, String title, String message, String link) {
        notifications.save(new Notification(employees.getReferenceById(recipientId), title,
                truncate(message), link, Instant.now(clock)));
    }

    private static String describe(LeaveEvent e) {
        String dates = e.startDate().equals(e.endDate())
                ? DATE.format(e.startDate())
                : DATE.format(e.startDate()) + " – " + DATE.format(e.endDate());
        return e.leaveType().getDisplayName().toLowerCase() + " (" + dates + ", " + plain(e.days()) + "d)";
    }

    private static String withRemarks(LeaveEvent e) {
        return e.remarks() == null ? "" : ": \"" + e.remarks() + "\"";
    }

    private static String plain(BigDecimal d) {
        return d.stripTrailingZeros().toPlainString();
    }

    private static String truncate(String s) {
        return s.length() > 500 ? s.substring(0, 497) + "..." : s;
    }
}
