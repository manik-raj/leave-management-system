package com.lms.leave;

import com.lms.holiday.Holiday;
import com.lms.holiday.HolidayRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkingDayCalculatorTest {

    @Mock
    HolidayRepository holidays;

    WorkingDayCalculator calculator;

    // 2026-12-07 is a Monday
    static final LocalDate MON = LocalDate.of(2026, 12, 7);
    static final LocalDate FRI = MON.plusDays(4);

    @BeforeEach
    void setUp() {
        calculator = new WorkingDayCalculator(holidays);
    }

    @Test
    void fullWeekIsFiveDays() {
        when(holidays.findByDateBetweenOrderByDate(any(), any())).thenReturn(List.of());
        assertThat(calculator.chargeableDays(MON, MON.plusDays(6), false)).isEqualByComparingTo("5");
    }

    @Test
    void fridayToMondaySkipsWeekend() {
        when(holidays.findByDateBetweenOrderByDate(any(), any())).thenReturn(List.of());
        assertThat(calculator.chargeableDays(FRI, FRI.plusDays(3), false)).isEqualByComparingTo("2");
    }

    @Test
    void holidaysAreNotCharged() {
        when(holidays.findByDateBetweenOrderByDate(any(), any()))
                .thenReturn(List.of(new Holiday(MON.plusDays(2), "Test holiday")));
        assertThat(calculator.chargeableDays(MON, FRI, false)).isEqualByComparingTo("4");
    }

    @Test
    void halfDayOnWorkingDayIsHalf() {
        when(holidays.findByDateBetweenOrderByDate(any(), any())).thenReturn(List.of());
        assertThat(calculator.chargeableDays(MON, MON, true)).isEqualByComparingTo(new BigDecimal("0.5"));
    }

    @Test
    void weekendOnlyIsZero() {
        when(holidays.findByDateBetweenOrderByDate(any(), any())).thenReturn(List.of());
        assertThat(calculator.chargeableDays(FRI.plusDays(1), FRI.plusDays(2), false)).isZero();
    }
}
