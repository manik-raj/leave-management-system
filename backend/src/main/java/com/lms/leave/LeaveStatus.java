package com.lms.leave;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Leave request lifecycle as a finite state machine. All allowed transitions are declared in one place,
 * so an illegal change (e.g. REJECTED -> APPROVED) is impossible anywhere in the code.
 *
 * <pre>
 * PENDING ──approve──► APPROVED ──request cancel──► CANCELLATION_PENDING ──approve──► CANCELLED
 *    │                    │                                   └──reject──► APPROVED
 *    │                    └──cancel (no manager)──► CANCELLED
 *    ├──reject──► REJECTED
 *    └──cancel──► CANCELLED
 * </pre>
 */
public enum LeaveStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED,
    CANCELLATION_PENDING;

    private static final Map<LeaveStatus, Set<LeaveStatus>> TRANSITIONS = new EnumMap<>(LeaveStatus.class);

    static {
        TRANSITIONS.put(PENDING, EnumSet.of(APPROVED, REJECTED, CANCELLED));
        TRANSITIONS.put(APPROVED, EnumSet.of(CANCELLATION_PENDING, CANCELLED));
        TRANSITIONS.put(CANCELLATION_PENDING, EnumSet.of(CANCELLED, APPROVED));
        TRANSITIONS.put(REJECTED, EnumSet.noneOf(LeaveStatus.class));
        TRANSITIONS.put(CANCELLED, EnumSet.noneOf(LeaveStatus.class));
    }

    /** Statuses whose days are still deducted from the balance (and that block overlapping requests). */
    public static final Set<LeaveStatus> ACTIVE = EnumSet.of(PENDING, APPROVED, CANCELLATION_PENDING);

    /** Statuses that wait for a manager's decision. */
    public static final Set<LeaveStatus> AWAITING_DECISION = EnumSet.of(PENDING, CANCELLATION_PENDING);

    public boolean canTransitionTo(LeaveStatus next) {
        return TRANSITIONS.get(this).contains(next);
    }

    public boolean isFinal() {
        return TRANSITIONS.get(this).isEmpty();
    }
}
