package com.lms.leave;

import com.lms.holiday.Holiday;
import com.lms.holiday.HolidayRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Counts chargeable leave days: weekends and public holidays inside the range are free.
 * Example: Fri -> Mon = 2 days (Sat/Sun skipped). A half day is 0.5 and only valid for a single date.
 */
@Component
public class WorkingDayCalculator {

    private final HolidayRepository holidays;

    public WorkingDayCalculator(HolidayRepository holidays) {
        this.holidays = holidays;
    }

    public BigDecimal chargeableDays(LocalDate start, LocalDate end, boolean halfDay) {
        Set<LocalDate> holidayDates = holidays.findByDateBetweenOrderByDate(start, end).stream()
                .map(Holiday::getDate)
                .collect(Collectors.toSet());

        long workingDays = start.datesUntil(end.plusDays(1))
                .filter(d -> !isWeekend(d) && !holidayDates.contains(d))
                .count();

        if (halfDay) {
            return workingDays == 1 ? new BigDecimal("0.5") : BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(workingDays).setScale(1);
    }

    public static boolean isWeekend(LocalDate date) {
        DayOfWeek d = date.getDayOfWeek();
        return d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY;
    }
}
