package com.scheduling.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Đại diện cho bài toán xếp lịch nhân viên.
 * Bao gồm tất cả các tập hợp (sets) và tham số (parameters) cần thiết.
 */
public class SchedulingProblem {
    private final Set<Employee> employees;  // Tập E
    private final Set<Role> roles;          // Tập R
    private final Set<Shift> shifts;        // Tập S
    private final Map<Role, Map<Integer, Map<Integer, Integer>>> demandMatrix;  // D[r,day,hour]: Nhu cầu theo ngày

    public SchedulingProblem() {
        this.employees = new HashSet<>();
        this.roles = new HashSet<>();
        this.shifts = new HashSet<>();
        this.demandMatrix = new HashMap<>();
    }

    // ========== Employees ==========
    public void addEmployee(Employee employee) {
        employees.add(Objects.requireNonNull(employee, "Employee cannot be null"));
    }

    public Set<Employee> getEmployees() {
        return Collections.unmodifiableSet(employees);
    }

    public Employee getEmployeeById(String id) {
        return employees.stream()
                .filter(e -> e.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    // ========== Roles ==========
    public void addRole(Role role) {
        roles.add(Objects.requireNonNull(role, "Role cannot be null"));
        if (!demandMatrix.containsKey(role)) {
            demandMatrix.put(role, new HashMap<>());
        }
    }

    public Set<Role> getRoles() {
        return Collections.unmodifiableSet(roles);
    }

    public Role getRoleById(String id) {
        return roles.stream()
                .filter(r -> r.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    // ========== Shifts ==========
    public void addShift(Shift shift) {
        shifts.add(Objects.requireNonNull(shift, "Shift cannot be null"));
    }

    public Set<Shift> getShifts() {
        return Collections.unmodifiableSet(shifts);
    }

    public Shift getShiftById(String id) {
        return shifts.stream()
                .filter(s -> s.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    // ========== Demand Matrix ==========
    public void setDemand(Role role, int day, int hour, int demand) {
        if (hour < 0 || hour >= 24) {
            throw new IllegalArgumentException("Hour must be between 0 and 23");
        }
        if (day < 0 || day > 6) {
            throw new IllegalArgumentException("Day must be between 0 and 6");
        }
        demandMatrix.computeIfAbsent(role, k -> new HashMap<>())
                   .computeIfAbsent(day, k -> new HashMap<>())
                   .put(hour, demand);
    }

    public void setDemand(Role role, int hour, int demand) {
        // Default: set demand for all days (for backward compatibility)
        for (int day = 0; day < 7; day++) {
            setDemand(role, day, hour, demand);
        }
    }

    public int getDemand(Role role, int day, int hour) {
        return demandMatrix.getOrDefault(role, new HashMap<>())
                .getOrDefault(day, new HashMap<>())
                .getOrDefault(hour, 0);
    }

    public int getDemand(Role role, int hour) {
        // Default: get demand from day 0 (Monday) for backward compatibility
        return getDemand(role, 0, hour);
    }

    public Map<Integer, Integer> getDemandForRole(Role role) {
        // Return demand for day 0 (Monday) for backward compatibility
        return Collections.unmodifiableMap(
            demandMatrix.getOrDefault(role, new HashMap<>()).getOrDefault(0, new HashMap<>())
        );
    }

    public Map<Integer, Map<Integer, Integer>> getDemandForRoleByDay(Role role) {
        Map<Integer, Map<Integer, Integer>> result = new HashMap<>();
        Map<Integer, Map<Integer, Integer>> roleDemand = demandMatrix.getOrDefault(role, new HashMap<>());
        for (Map.Entry<Integer, Map<Integer, Integer>> entry : roleDemand.entrySet()) {
            result.put(entry.getKey(), Collections.unmodifiableMap(entry.getValue()));
        }
        return result;
    }

    // ========== Validation ==========
    public boolean isValid() {
        return !employees.isEmpty() && !roles.isEmpty() && !shifts.isEmpty() && !demandMatrix.isEmpty();
    }

    // ========== Summary ==========
    @Override
    public String toString() {
        return String.format(
                "SchedulingProblem{|E|=%d employees, |R|=%d roles, |S|=%d shifts}",
                employees.size(), roles.size(), shifts.size()
        );
    }
}
