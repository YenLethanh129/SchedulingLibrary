package com.scheduling.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Đại diện cho một nhân viên.
 * Mỗi nhân viên có tập hợp các vai trò mà họ có thể làm.
 * Availability được lưu trữ chi tiết cho mỗi ngày trong tuần.
 */
public class Employee {
    private final String id;
    private final String name;
    private final Set<Role> skillSet;  // Tập hợp các vai trò mà người này có thể làm
    
    /**
     * Lưu trữ khung giờ sẵn sàng làm việc cho mỗi ngày trong tuần.
     * Key: dayOfWeek (0 = Thứ 2, 6 = Chủ Nhật)
     * Value: TimeRange chứa start và end hour
     */
    private final Map<Integer, TimeRange> weeklyAvailability;

    /**
     * Lớp con đại diện cho khung giờ sẵn sàng làm việc.
     */
    public static class TimeRange {
        private final int startHour;
        private final int endHour;

        public TimeRange(int startHour, int endHour) {
            if (startHour < 0 || startHour > 24) {
                throw new IllegalArgumentException("Start hour must be between 0 and 24");
            }
            if (endHour < 0 || endHour > 24) {
                throw new IllegalArgumentException("End hour must be between 0 and 24");
            }
            // Cho phép start == end để biểu diễn ngày nghỉ hoàn toàn (off day)
            if (startHour > endHour) {
                throw new IllegalArgumentException("End hour must be greater than or equal to start hour");
            }
            this.startHour = startHour;
            this.endHour = endHour;
        }

        public int getStartHour() {
            return startHour;
        }

        public int getEndHour() {
            return endHour;
        }

        @Override
        public String toString() {
            return String.format("%02d:00-%02d:00", startHour, endHour);
        }
    }

    public Employee(String id, String name) {
        this.id = Objects.requireNonNull(id, "Employee ID cannot be null");
        this.name = Objects.requireNonNull(name, "Employee name cannot be null");
        this.skillSet = new HashSet<>();
        this.weeklyAvailability = new HashMap<>();
        
        // Mặc định availability là toàn ngày (0-24) cho cả tuần
        for (int i = 0; i < 7; i++) {
            this.weeklyAvailability.put(i, new TimeRange(0, 24));
        }
    }

    /**
     * Thiết lập khung giờ sẵn sàng làm việc của nhân viên cho một ngày cụ thể.
     * @param dayOfWeek Ngày trong tuần (0 = Thứ 2, 6 = Chủ Nhật)
     * @param start Giờ bắt đầu (0-23)
     * @param end Giờ kết thúc (1-24), phải lớn hơn start
     */
    public void setAvailability(int dayOfWeek, int start, int end) {
        if (dayOfWeek < 0 || dayOfWeek > 6) {
            throw new IllegalArgumentException("Day of week must be between 0 and 6");
        }
        this.weeklyAvailability.put(dayOfWeek, new TimeRange(start, end));
    }

    /**
     * Thiết lập khung giờ sẵn sàng làm việc của nhân viên cho cả tuần (cùng khung giờ mỗi ngày).
     * @param start Giờ bắt đầu (0-23)
     * @param end Giờ kết thúc (1-24), phải lớn hơn start
     */
    public void setWeeklyAvailability(int start, int end) {
        TimeRange timeRange = new TimeRange(start, end);
        for (int i = 0; i < 7; i++) {
            this.weeklyAvailability.put(i, timeRange);
        }
    }

    /**
     * Lấy khung giờ sẵn sàng làm việc cho một ngày cụ thể.
     * @param dayOfWeek Ngày trong tuần (0 = Thứ 2, 6 = Chủ Nhật)
     * @return TimeRange chứa start và end hour
     */
    public TimeRange getAvailability(int dayOfWeek) {
        if (dayOfWeek < 0 || dayOfWeek > 6) {
            throw new IllegalArgumentException("Day of week must be between 0 and 6");
        }
        return weeklyAvailability.get(dayOfWeek);
    }

    /**
     * Lấy giờ bắt đầu sẵn sàng làm việc cho một ngày cụ thể.
     * @param dayOfWeek Ngày trong tuần (0 = Thứ 2, 6 = Chủ Nhật)
     * @return Giờ bắt đầu (0-23)
     */
    public int getAvailabilityStart(int dayOfWeek) {
        return getAvailability(dayOfWeek).getStartHour();
    }

    /**
     * Lấy giờ kết thúc sẵn sàng làm việc cho một ngày cụ thể.
     * @param dayOfWeek Ngày trong tuần (0 = Thứ 2, 6 = Chủ Nhật)
     * @return Giờ kết thúc (1-24)
     */
    public int getAvailabilityEnd(int dayOfWeek) {
        return getAvailability(dayOfWeek).getEndHour();
    }

    /**
     * Lấy toàn bộ availability cho cả tuần.
     * @return Map<dayOfWeek, TimeRange> không thể sửa đổi
     */
    public Map<Integer, TimeRange> getWeeklyAvailability() {
        return Collections.unmodifiableMap(weeklyAvailability);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void addSkill(Role role) {
        skillSet.add(Objects.requireNonNull(role, "Role cannot be null"));
    }

    public void addSkills(Set<Role> roles) {
        skillSet.addAll(roles);
    }

    public boolean hasSkill(Role role) {
        return skillSet.contains(role);
    }

    public Set<Role> getSkillSet() {
        return Collections.unmodifiableSet(skillSet);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Employee employee = (Employee) o;
        return Objects.equals(id, employee.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return String.format("Employee{id='%s', name='%s', skills=%s}", id, name, skillSet);
    }
}

