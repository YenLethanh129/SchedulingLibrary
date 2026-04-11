package com.scheduling.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.scheduling.model.Employee;
import com.scheduling.model.Shift;

/**
 * Đại diện cho một lịch làm việc của nhân viên.
 */
public class EmployeeSchedule {
    private final Employee employee;
    // Map<dayOfWeek, List<ShiftAssignment>> - dayOfWeek: 0 (Thứ 2) to 6 (Chủ Nhật)
    private final Map<Integer, List<ShiftAssignment>> assignmentsByDay;
    private int totalHours;

    public EmployeeSchedule(Employee employee) {
        this.employee = Objects.requireNonNull(employee, "Employee cannot be null");
        this.assignmentsByDay = new HashMap<>();
        this.totalHours = 0;
        
        // Initialize empty lists for each day
        for (int day = 0; day < 7; day++) {
            assignmentsByDay.put(day, new ArrayList<>());
        }
    }

    public Employee getEmployee() {
        return employee;
    }

    /**
     * Thêm một phân công cho ngày cụ thể.
     * @param dayOfWeek Ngày trong tuần (0 = Thứ 2, 6 = Chủ Nhật)
     * @param shift Ca làm việc
     * @param role Vai trò
     */
    public void addAssignment(int dayOfWeek, Shift shift, Role role) {
        if (dayOfWeek < 0 || dayOfWeek > 6) {
            throw new IllegalArgumentException("Day of week must be between 0 and 6");
        }
        assignmentsByDay.get(dayOfWeek).add(new ShiftAssignment(shift, role));
        totalHours += shift.getDuration();
    }

    public List<ShiftAssignment> getAssignmentsForDay(int dayOfWeek) {
        if (dayOfWeek < 0 || dayOfWeek > 6) {
            throw new IllegalArgumentException("Day of week must be between 0 and 6");
        }
        return Collections.unmodifiableList(assignmentsByDay.get(dayOfWeek));
    }

    public Map<Integer, List<ShiftAssignment>> getAssignmentsByDay() {
        return Collections.unmodifiableMap(assignmentsByDay);
    }

    public int getTotalHours() {
        return totalHours;
    }

    @Override
    public String toString() {
        return String.format("EmployeeSchedule{employee=%s, assignments=%d, totalHours=%d}",
                employee.getId(), assignmentsByDay.values().stream().mapToInt(List::size).sum(), totalHours);
    }

    /**
     * Lớp con đại diện cho một phân công cụ thể.
     */
    public static class ShiftAssignment {
        private final Shift shift;
        private final Role role;

        public ShiftAssignment(Shift shift, Role role) {
            this.shift = Objects.requireNonNull(shift, "Shift cannot be null");
            this.role = Objects.requireNonNull(role, "Role cannot be null");
        }

        public Shift getShift() {
            return shift;
        }

        public Role getRole() {
            return role;
        }

        @Override
        public String toString() {
            return String.format("ShiftAssignment{shift=%s, role=%s}",
                    shift.getId(), role.getId());
        }
    }
}
