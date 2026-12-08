package com.elderly.service.impl;

import com.elderly.entity.Reminder;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReminderScheduleTest {
    private Reminder reminder(String type, int day, int hour) {
        Reminder r = new Reminder();
        r.setRemindType(type); r.setDayOfWeek(day); r.setDayOfMonth(day);
        r.setRemindTime(LocalTime.of(hour, 0));
        return r;
    }

    @Test void weeklyUsesTodayUntilScheduledTimeHasPassed() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 10, 10, 0);
        assertEquals(now.withHour(11), ReminderServiceImpl.calcNextTrigger(reminder("WEEKLY", 2, 11), now));
        assertEquals(now.plusWeeks(1), ReminderServiceImpl.calcNextTrigger(reminder("WEEKLY", 2, 10), now));
    }

    @Test void monthlyUsesTodayAndClampsShortMonths() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 10, 10, 0);
        assertEquals(now.withHour(11), ReminderServiceImpl.calcNextTrigger(reminder("MONTHLY", 10, 11), now));
        assertEquals(now.plusMonths(1), ReminderServiceImpl.calcNextTrigger(reminder("MONTHLY", 10, 10), now));
        assertEquals(LocalDateTime.of(2026, 2, 28, 11, 0), ReminderServiceImpl.calcNextTrigger(
                reminder("MONTHLY", 31, 11), LocalDateTime.of(2026, 1, 31, 12, 0)));
    }
}
