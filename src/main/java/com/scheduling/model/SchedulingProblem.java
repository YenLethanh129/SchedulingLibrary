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
    private final Map<Role, Map<Integer, Integer>> demandMatrix;  // D[r,t]: Nhu cầu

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
    public void setDemand(Role role, int hour, int demand) {
        if (hour < 0 || hour >= 24) {
            throw new IllegalArgumentException("Hour must be between 0 and 23");
        }
        demandMatrix.computeIfAbsent(role, k -> new HashMap<>()).put(hour, demand);
    }

    public int getDemand(Role role, int hour) {
        return demandMatrix.getOrDefault(role, new HashMap<>()).getOrDefault(hour, 0);
    }

    public Map<Integer, Integer> getDemandForRole(Role role) {
        return Collections.unmodifiableMap(demandMatrix.getOrDefault(role, new HashMap<>()));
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
