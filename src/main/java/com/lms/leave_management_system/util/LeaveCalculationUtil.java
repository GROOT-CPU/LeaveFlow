
package com.lms.leave_management_system.util;

import java.time.DayOfWeek;
import java.time.LocalDate;

public class LeaveCalculationUtil {

    public static int calculateWorkingDays(
            LocalDate startDate,
            LocalDate endDate
    ) {

        int workingDays = 0;

        LocalDate currentDate = startDate;

        while (!currentDate.isAfter(endDate)) {

            DayOfWeek day = currentDate.getDayOfWeek();

            if (day != DayOfWeek.SATURDAY &&
                day != DayOfWeek.SUNDAY) {

                workingDays++;
            }

            currentDate = currentDate.plusDays(1);
            
        }
// monday+ tuderday
        return workingDays;
    }
}
