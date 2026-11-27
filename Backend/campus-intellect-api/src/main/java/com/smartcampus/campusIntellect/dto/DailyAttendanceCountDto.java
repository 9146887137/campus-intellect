package com.smartcampus.campusIntellect.dto;

import java.time.LocalDate;

/**
 * Daily attendance count for institution-wide reports.
 */
public class DailyAttendanceCountDto {
    private LocalDate date;
    private long count;

    public DailyAttendanceCountDto(LocalDate date, long count) {
        this.date = date;
        this.count = count;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public long getCount() {
        return count;
    }

    public void setCount(long count) {
        this.count = count;
    }
}
