package com.lms.leave;

import java.util.Arrays;
import java.util.List;

public enum LeaveType {
    EARNED("Earned Leave", true),
    CASUAL("Casual Leave", true),
    FLEXI("Flexi Leave", false),
    SICK("Sick Leave", true);

    private final String displayName;
    /** Whether the monthly job credits this type automatically (Flexi is granted by managers only). */
    private final boolean accruesMonthly;

    LeaveType(String displayName, boolean accruesMonthly) {
        this.displayName = displayName;
        this.accruesMonthly = accruesMonthly;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean accruesMonthly() {
        return accruesMonthly;
    }

    public static List<LeaveType> monthlyAccruing() {
        return Arrays.stream(values()).filter(LeaveType::accruesMonthly).toList();
    }
}
