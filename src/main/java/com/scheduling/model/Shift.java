package com.scheduling.model;

import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Đại diện cho một ca làm việc.
 * Ca được định nghĩa bởi giờ bắt đầu (startHour), độ dài (duration) từ 5-8 tiếng, và ngày trong tuần.
 */
public class Shift {
    private final String id;
    private final int startHour;
    private final int duration;  // Độ dài ca (5-8 tiếng)
    private final int dayOfWeek; // Ngày trong tuần (0 = Thứ 2, 6 = Chủ Nhật, -1 = áp dụng cho tất cả các ngày)
    private final Set<Integer> coveredHours;

    public Shift(String id, int startHour, int duration) {
        this(id, startHour, duration, -1); // Default: áp dụng cho tất cả các ngày
    }

    public Shift(String id, int startHour, int duration, int dayOfWeek) {
        if (duration < 5 || duration > 8) {
            throw new IllegalArgumentException("Shift duration must be between 5 and 8 hours");
        }
        if (startHour < 0 || startHour >= 24) {
            throw new IllegalArgumentException("Start hour must be between 0 and 23");
        }
        if (dayOfWeek < -1 || dayOfWeek > 6) {
            throw new IllegalArgumentException("Day of week must be between 0 and 6, or -1 for all days");
        }

        this.id = Objects.requireNonNull(id, "Shift ID cannot be null");
        this.startHour = startHour;
        this.duration = duration;
        this.dayOfWeek = dayOfWeek;
        this.coveredHours = computeCoveredHours(startHour, duration);
    }

    private Set<Integer> computeCoveredHours(int start, int len) {
        Set<Integer> hours = new HashSet<>();
        for (int i = 0; i < len; i++) {
            hours.add((start + i) % 24);
        }
        return Collections.unmodifiableSet(hours);
    }

    public String getId() {
        return id;
    }

    public int getStartHour() {
        return startHour;
    }

    public int getDuration() {
        return duration;
    }

    public int getDayOfWeek() {
        return dayOfWeek;
    }

    public Set<Integer> getCoveredHours() {
        return coveredHours;
    }

    public boolean covers(int hour) {
        return coveredHours.contains(hour);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Shift shift = (Shift) o;
        return Objects.equals(id, shift.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        String dayStr = dayOfWeek == -1 ? "all days" : "day " + dayOfWeek;
        return String.format("Shift{id='%s', start=%02d:00, duration=%d, day=%s, covers=%s}",
                id, startHour, duration, dayStr, coveredHours);
    }
}
