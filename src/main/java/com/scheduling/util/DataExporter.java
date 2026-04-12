package com.scheduling.util;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scheduling.model.Employee;
import com.scheduling.model.EmployeeSchedule;
import com.scheduling.model.Role;
import com.scheduling.model.SchedulingProblem;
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

    /**
     * Hiển thị lịch làm việc dưới dạng bảng theo vai trò.
     * Mỗi vai trò một bảng riêng, cột là các ngày trong tuần, hàng là nhân viên.
     * Ô chứa thời gian làm việc (vd: "6-14") hoặc trống nếu không làm.
     */
    public static void printScheduleInTableFormat(SchedulingSolution solution, SchedulingProblem problem) {
        List<Role> roles = new ArrayList<>(problem.getRoles());
        Collections.sort(roles, Comparator.comparing(Role::getId));
        
        String[] days = {"Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ Nhật"};
        
        for (Role role : roles) {
            System.out.println("\n" + "=".repeat(120));
            System.out.println("BẢNG LỊCH LÀM VIỆC - CHỨC VỤ: " + role.getName() + " (" + role.getId() + ")");
            System.out.println("=".repeat(120));
            
            // Print header
            System.out.printf("%-25s", "Nhân viên");
            for (String day : days) {
                System.out.printf("%-15s", day);
            }
            System.out.println();
            System.out.println("-".repeat(120));
            
            // Get employees with this role
            List<Employee> employeesWithRole = new ArrayList<>();
            for (Employee emp : problem.getEmployees()) {
                if (emp.hasSkill(role)) {
                    employeesWithRole.add(emp);
                }
            }
            employeesWithRole.sort(Comparator.comparing(Employee::getId));
            
            // Print each employee's schedule
            for (Employee emp : employeesWithRole) {
                EmployeeSchedule schedule = solution.getScheduleForEmployee(emp);
                System.out.printf("%-25s", emp.getName());
                
                for (int dayIdx = 0; dayIdx < 7; dayIdx++) {
                    String shiftInfo = getShiftTimeRangeForEmployeeOnDay(schedule, dayIdx, role);
                    System.out.printf("%-15s", shiftInfo);
                }
                System.out.println();
            }
            
            // Print summary
            System.out.println("-".repeat(120));
            System.out.printf("%-25s", "Tổng nhân viên/ngày");
            for (int dayIdx = 0; dayIdx < 7; dayIdx++) {
                int count = countEmployeesWorkingOnDay(employeesWithRole, solution, dayIdx, role);
                System.out.printf("%-15s", count);
            }
            System.out.println();
        }
    }

    /**
     * Lấy khoảng thời gian làm việc của nhân viên trong một ngày cụ thể cho một vai trò.
     */
    private static String getShiftTimeRangeForEmployeeOnDay(EmployeeSchedule schedule, int dayIndex, Role role) {
        if (schedule == null) {
            return "";
        }
        
        List<EmployeeSchedule.ShiftAssignment> assignments = schedule.getAssignmentsForDay(dayIndex);
        if (assignments.isEmpty()) {
            return "";
        }
        
        // Tìm assignment cho vai trò này
        for (EmployeeSchedule.ShiftAssignment assignment : assignments) {
            if (assignment.getRole().getId().equals(role.getId())) {
                Shift shift = assignment.getShift();
                int startHour = shift.getStartHour();
                int endHour = startHour + shift.getDuration();
                return String.format("%d-%d", startHour, endHour);
            }
        }
        
        return "";
    }

    /**
     * Đếm số nhân viên làm việc trong một ngày cho một vai trò cụ thể.
     */
    private static int countEmployeesWorkingOnDay(List<Employee> employees, SchedulingSolution solution, int dayIndex, Role role) {
        int count = 0;
        for (Employee emp : employees) {
            EmployeeSchedule schedule = solution.getScheduleForEmployee(emp);
            if (schedule != null) {
                List<EmployeeSchedule.ShiftAssignment> assignments = schedule.getAssignmentsForDay(dayIndex);
                for (EmployeeSchedule.ShiftAssignment assignment : assignments) {
                    if (assignment.getRole().getId().equals(role.getId())) {
                        count++;
                        break;
                    }
                }
            }
        }
        return count;
    }
}
