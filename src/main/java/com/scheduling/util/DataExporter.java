package com.scheduling.util;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scheduling.model.Employee;
import com.scheduling.model.SchedulingSolution;
import com.scheduling.model.Shift;

/**
 * Xuất kết quả giải pháp ra file JSON.
 */
public class DataExporter {
    private static final Logger logger = LoggerFactory.getLogger(DataExporter.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Xuất kết quả giải pháp ra file JSON.
     */
    public static void exportToJson(SchedulingSolution solution, String filePath) throws IOException {
        logger.info("Exporting solution to JSON file: {}", filePath);

        Map<String, Object> result = new LinkedHashMap<>();

        // Trạng thái giải
        result.put("status", solution.getSolverStatus());
        result.put("feasible", solution.isFeasible());
        result.put("objectiveValue", solution.getObjectiveValue());
        result.put("totalAssignments", solution.getTotalAssignments());
        result.put("solvingTimeMs", solution.getSolvingTimeMs());

        // Chi tiết lịch
        Map<String, Object> schedules = new LinkedHashMap<>();
        solution.getSchedules().forEach((emp, schedule) -> {
            Map<String, Object> empData = new LinkedHashMap<>();
            empData.put("name", emp.getName());
            empData.put("totalHours", schedule.getTotalHours());

             List<Map<String, Object>> assignments = new ArrayList<>();
             // Flatten assignments from all days
             schedule.getAssignmentsByDay().values().stream()
                     .flatMap(List::stream)
                     .forEach(assign -> {
                         Map<String, Object> assignData = new LinkedHashMap<>();
                         assignData.put("shiftId", assign.getShift().getId());
                         assignData.put("roleId", assign.getRole().getId());
                         assignData.put("roleName", assign.getRole().getName());
                         assignData.put("duration", assign.getShift().getDuration());
                         assignData.put("startHour", assign.getShift().getStartHour());
                         assignments.add(assignData);
                     });

            empData.put("assignments", assignments);
            schedules.put(emp.getId(), empData);
        });

        result.put("schedules", schedules);

        // Ghi file
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(new File(filePath), result);
        logger.info("Successfully exported solution to {}", filePath);
    }

    /**
     * Xuất thống kê chi tiết ra console.
     */
    public static String generateReport(SchedulingSolution solution) {
        StringBuilder sb = new StringBuilder();

        sb.append("\n====== SCHEDULING REPORT ======\n");
        sb.append(String.format("Status: %s\n", solution.getSolverStatus()));
        sb.append(String.format("Feasible: %s\n", solution.isFeasible()));
        sb.append(String.format("Objective Value (Total Hours): %.0f\n", solution.getObjectiveValue()));
        sb.append(String.format("Total Assignments: %d\n", solution.getTotalAssignments()));
        sb.append(String.format("Solving Time: %d ms\n", solution.getSolvingTimeMs()));

         if (solution.isFeasible()) {
             sb.append("\n------ EMPLOYEE ASSIGNMENTS ------\n");
             solution.getSchedules().forEach((emp, schedule) -> {
                 sb.append(String.format("\n[%s] %s\n", emp.getId(), emp.getName()));
                 sb.append(String.format("  Total Hours: %d\n", schedule.getTotalHours()));
                 sb.append("  Shifts:\n");
                 // Flatten assignments from all days for display
                 schedule.getAssignmentsByDay().values().stream()
                         .flatMap(List::stream)
                         .forEach(assign -> {
                             sb.append(String.format("    • %s: %s (%d hours) as %s\n",
                                     assign.getShift().getId(),
                                     assign.getShift(),
                                     assign.getShift().getDuration(),
                                     assign.getRole().getName()));
                         });
             });
         }

        sb.append("\n==============================\n");
        return sb.toString();
    }
}
