
package com.lms.leave_management_system.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LeaveCalculationUtilTest {

    @Test
    void shouldCountFiveWorkingDaysForWeekdays() {

        LocalDate startDate = LocalDate.of(2026, 12, 7);
        LocalDate endDate = LocalDate.of(2026, 12, 11);

        int result = LeaveCalculationUtil.calculateWorkingDays(
                startDate, endDate
        );

        assertEquals(5, result);
    }

    @Test
    void shouldExcludeSaturdayAndSunday() {

        LocalDate startDate = LocalDate.of(2026, 12, 7);
        LocalDate endDate = LocalDate.of(2026, 12, 13);

        int result = LeaveCalculationUtil.calculateWorkingDays(
                startDate, endDate
        );

        assertEquals(5, result);
    }

    @Test
    void shouldReturnZeroForWeekendOnly() {

        LocalDate startDate = LocalDate.of(2026, 12, 12);
        LocalDate endDate = LocalDate.of(2026, 12, 13);

        int result = LeaveCalculationUtil.calculateWorkingDays(
                startDate, endDate
        );

        assertEquals(0, result);
    }

    @Test
    void shouldCountSingleWeekday() {

        LocalDate date = LocalDate.of(2026, 12, 7);

        int result = LeaveCalculationUtil.calculateWorkingDays(
                date, date
        );

        assertEquals(1, result);
    }

    @Test
    void shouldReturnZeroWhenStartDateIsAfterEndDate() {

        LocalDate startDate = LocalDate.of(2026, 12, 13);
        LocalDate endDate = LocalDate.of(2026, 12, 7);

        int result = LeaveCalculationUtil.calculateWorkingDays(
                startDate, endDate
        );

        assertEquals(0, result);
    }
}
