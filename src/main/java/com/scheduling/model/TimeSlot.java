package com.scheduling.model;

import java.util.Objects;

/**
 * Đại diện cho một khung giờ trong ngày.
 * Ví dụ: 6h (6:00-7:00), 7h (7:00-8:00), ..., 23h (23:00-24:00)
 */
public class TimeSlot {
    private final int hour;

    public TimeSlot(int hour) {
        if (hour < 0 || hour >= 24) {
            throw new IllegalArgumentException("Hour must be between 0 and 23");
        }
        this.hour = hour;
    }

    public int getHour() {
        return hour;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TimeSlot timeSlot = (TimeSlot) o;
        return hour == timeSlot.hour;
    }

    @Override
    public int hashCode() {
        return Objects.hash(hour);
    }

    @Override
    public String toString() {
        return String.format("%02d:00-%02d:00", hour, (hour + 1) % 24);
    }
}
