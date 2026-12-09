package com.lms.balance.dto;

import com.lms.balance.BalanceTransaction;
import com.lms.balance.LeaveBalance;
import com.lms.balance.TransactionType;
import com.lms.leave.LeaveType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

/** DTOs (records) for the balance API. Entities are never exposed directly to the client. */
public final class BalanceDtos {

    private BalanceDtos() {
    }

    public record BalanceResponse(LeaveType leaveType, String displayName, BigDecimal balance) {
        public static BalanceResponse from(LeaveBalance b) {
            return new BalanceResponse(b.getLeaveType(), b.getLeaveType().getDisplayName(), b.getBalance());
        }
    }

    public record TransactionResponse(Long id, LeaveType leaveType, BigDecimal amount, BigDecimal balanceAfter,
                                      TransactionType type, String note, Long leaveRequestId,
                                      String performedBy, Instant createdAt) {
        public static TransactionResponse from(BalanceTransaction t) {
            return new TransactionResponse(t.getId(), t.getLeaveType(), t.getAmount(), t.getBalanceAfter(),
                    t.getType(), t.getNote(),
                    t.getLeaveRequest() == null ? null : t.getLeaveRequest().getId(),
                    t.getPerformedBy() == null ? "System" : t.getPerformedBy().getFullName(),
                    t.getCreatedAt());
        }
    }

    public record GrantBalanceRequest(
            @NotNull Long employeeId,
            @NotNull LeaveType leaveType,
            @NotNull @DecimalMin(value = "0.5", message = "must be at least 0.5")
            @DecimalMax(value = "30", message = "must be at most 30") BigDecimal days,
            @NotBlank @Size(max = 200) String reason) {
    }
}
