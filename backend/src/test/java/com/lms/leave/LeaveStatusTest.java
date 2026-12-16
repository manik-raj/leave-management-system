package com.lms.leave;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class LeaveStatusTest {

    @ParameterizedTest(name = "{0} -> {1} allowed={2}")
    @CsvSource({
            "PENDING, APPROVED, true",
            "PENDING, REJECTED, true",
            "PENDING, CANCELLED, true",
            "PENDING, CANCELLATION_PENDING, false",
            "APPROVED, CANCELLATION_PENDING, true",
            "APPROVED, REJECTED, false",
            "CANCELLATION_PENDING, CANCELLED, true",
            "CANCELLATION_PENDING, APPROVED, true",
            "REJECTED, APPROVED, false",
            "CANCELLED, PENDING, false"
    })
    void transitions(LeaveStatus from, LeaveStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }

    @Test
    void rejectedAndCancelledAreFinal() {
        assertThat(LeaveStatus.REJECTED.isFinal()).isTrue();
        assertThat(LeaveStatus.CANCELLED.isFinal()).isTrue();
        assertThat(LeaveStatus.PENDING.isFinal()).isFalse();
    }
}
