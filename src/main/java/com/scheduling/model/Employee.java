package com.scheduling.model;

import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Đại diện cho một nhân viên.
 * Mỗi nhân viên có tập hợp các vai trò mà họ có thể làm.
 */
public class Employee {
    private final String id;
    private final String name;
    private final Set<Role> skillSet;  // Tập hợp các vai trò mà người này có thể làm
    private final int[] availabilityStart; // Giờ bắt đầu sẵn sàng làm việc cho mỗi ngày trong tuần (0-23)
    private final int[] availabilityEnd;   // Giờ kết thúc sẵn sàng làm việc cho mỗi ngày trong tuần (0-23)

    public Employee(String id, String name) {
        this.id = Objects.requireNonNull(id, "Employee ID cannot be null");
        this.name = Objects.requireNonNull(name, "Employee name cannot be null");
        this.skillSet = new HashSet<>();
        // Mặc định availability là toàn ngày (0-23) cho cả tuần
        this.availabilityStart = new int[7];
        this.availabilityEnd = new int[7];
        for (int i = 0; i < 7; i++) {
            this.availabilityStart[i] = 0;
            this.availabilityEnd[i] = 23;
        }
    }

    /**
     * Thiết lập khung giờ sẵn sàng làm việc của nhân viên cho một ngày cụ thể.
     * @param dayOfWeek Ngày trong tuần (0 = Thứ 2, 6 = Chủ Nhật)
     * @param start Giờ bắt đầu (0-23)
     * @param end Giờ kết thúc (0-23), phải lớn hơn start
     */
    public void setAvailability(int dayOfWeek, int start, int end) {
        if (dayOfWeek < 0 || dayOfWeek > 6) {
            throw new IllegalArgumentException("Day of week must be between 0 and 6");
        }
        if (start < 0 || start > 23) {
            throw new IllegalArgumentException("Start hour must be between 0 and 23");
        }
        if (end < 0 || end > 23) {
            throw new IllegalArgumentException("End hour must be between 0 and 23");
        }
        if (start >= end) {
            throw new IllegalArgumentException("End hour must be greater than start hour");
        }
        this.availabilityStart[dayOfWeek] = start;
        this.availabilityEnd[dayOfWeek] = end;
    }

    /**
     * Thiết lập khung giờ sẵn sàng làm việc của nhân viên cho cả tuần (cùng khung giờ mỗi ngày).
     * @param start Giờ bắt đầu (0-23)
     * @param end Giờ kết thúc (0-23), phải lớn hơn start
     */
    public void setWeeklyAvailability(int start, int end) {
        if (start < 0 || start > 23) {
            throw new IllegalArgumentException("Start hour must be between 0 and 23");
        }
        if (end < 0 || end > 23) {
            throw new IllegalArgumentException("End hour must be between 0 and 23");
        }
        if (start >= end) {
            throw new IllegalArgumentException("End hour must be greater than start hour");
        }
        for (int i = 0; i < 7; i++) {
            this.availabilityStart[i] = start;
            this.availabilityEnd[i] = end;
        }
    }

    public int getAvailabilityStart(int dayOfWeek) {
        if (dayOfWeek < 0 || dayOfWeek > 6) {
            throw new IllegalArgumentException("Day of week must be between 0 and 6");
        }
        return availabilityStart[dayOfWeek];
    }

    public int getAvailabilityEnd(int dayOfWeek) {
        if (dayOfWeek < 0 || dayOfWeek > 6) {
            throw new IllegalArgumentException("Day of week must be between 0 and 6");
        }
        return availabilityEnd[dayOfWeek];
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
