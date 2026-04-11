package com.scheduling.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.scheduling.model.Employee;

/**
 * Đại diện cho kết quả sau khi giải bài toán xếp lịch.
 */
public class SchedulingSolution {
    private final double objectiveValue;  // Tổng giờ làm việc
    private final Map<Employee, EmployeeSchedule> schedules;
    private final boolean isFeasible;  // Có khả hành hay không?
    private final String solverStatus;
    private final long solvingTimeMs;
    private String diagnosticMessage;

    public SchedulingSolution(double objectiveValue, 
                             Map<Employee, EmployeeSchedule> schedules,
                             boolean isFeasible,
                             String solverStatus,
                             long solvingTimeMs) {
        this.objectiveValue = objectiveValue;
        this.schedules = new HashMap<>(schedules);
        this.isFeasible = isFeasible;
        this.solverStatus = solverStatus;
        this.solvingTimeMs = solvingTimeMs;
        this.diagnosticMessage = null;
    }

    public void setDiagnosticMessage(String message) {
        this.diagnosticMessage = message;
    }

    public String getDiagnosticMessage() {
        return diagnosticMessage;
    }

    public double getObjectiveValue() {
        return objectiveValue;
    }

    public Map<Employee, EmployeeSchedule> getSchedules() {
        return Collections.unmodifiableMap(schedules);
    }

    public EmployeeSchedule getScheduleForEmployee(Employee employee) {
        return schedules.get(employee);
    }

    public boolean isFeasible() {
        return isFeasible;
    }

    public String getSolverStatus() {
        return solverStatus;
    }

    public long getSolvingTimeMs() {
        return solvingTimeMs;
    }

    public int getTotalAssignments() {
        return schedules.values().stream()
                .mapToInt(s -> s.getAssignmentsByDay().values().stream()
                        .mapToInt(List::size)
                        .sum())
                .sum();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("SchedulingSolution{\n");
        sb.append("  Status: ").append(solverStatus).append("\n");
        sb.append("  Feasible: ").append(isFeasible).append("\n");
        sb.append("  Objective Value (Total Hours): ").append(objectiveValue).append("\n");
        sb.append("  Total Assignments: ").append(getTotalAssignments()).append("\n");
        sb.append("  Solving Time: ").append(solvingTimeMs).append(" ms\n");

        if (!isFeasible && diagnosticMessage != null) {
            sb.append("\n  DIAGNOSTIC REPORT:\n");
            sb.append("  ─────────────────\n");
            sb.append("  ").append(diagnosticMessage.replace("\n", "\n  ")).append("\n");
        }

         sb.append("  Schedules:\n");
         schedules.forEach((emp, schedule) -> {
             // Check if employee has any assignments across all days
             boolean hasAssignments = schedule.getAssignmentsByDay().values().stream()
                     .flatMap(List::stream)
                     .findAny()
                     .isPresent();
             if (hasAssignments) {
                 sb.append("    - ").append(emp.getName()).append(" (ID: ").append(emp.getId())
                         .append("): ").append(schedule.getTotalHours()).append(" hours\n");
                 
                 // Iterate through all days and their assignments
                 for (int day = 0; day < 7; day++) {
                     List<EmployeeSchedule.ShiftAssignment> dayAssignments = schedule.getAssignmentsForDay(day);
                     for (EmployeeSchedule.ShiftAssignment assign : dayAssignments) {
                         sb.append("        • ").append(assign.getShift().getId())
                                 .append(" as ").append(assign.getRole().getName()).append("\n");
                     }
                 }
             }
         });

        sb.append("}");
        return sb.toString();
    }
}
