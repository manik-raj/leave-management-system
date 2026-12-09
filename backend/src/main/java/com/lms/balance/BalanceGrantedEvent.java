package com.lms.balance;

import com.lms.leave.LeaveType;

import java.math.BigDecimal;

public record BalanceGrantedEvent(Long employeeId, LeaveType leaveType, BigDecimal days,
                                  String grantedBy, String reason) {
}
