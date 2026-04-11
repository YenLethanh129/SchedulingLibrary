package com.scheduling;

import com.scheduling.model.*;
import com.scheduling.util.DataLoader;
import com.scheduling.util.DataExporter;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Main application class for the staff scheduling system.
 */
public class Main {
    public static void main(String[] args) {
        System.out.println("Welcome to the Staff Scheduling Application!");
        
        // Process sample input
//        processSchedule("sample_input.json", "Sample Input (40 Employees)");

        // Process 5 additional test cases
        for (int i = 1; i <= 2; i++) {
            String filename = String.format("test_case_%d.json", i);
            processSchedule(filename, String.format("Test Case %d", i));
        }
    }
    
    private static void processSchedule(String filename, String title) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println(title);
        System.out.println("=".repeat(60));
        
        try {
            SchedulingProblem problem = DataLoader.loadFromJson(filename);
            var solver = new com.scheduling.solver.SchedulingSolver(problem, 30000);
            var solution = solver.solve();

            System.out.println("Status: " + solution.getSolverStatus());
            System.out.println("Feasible: " + solution.isFeasible());
            System.out.println("Total Working Hours: " + (int)solution.getObjectiveValue());
            System.out.println("Solving Time: " + solution.getSolvingTimeMs() + " ms");
            
            if (solution.isFeasible()) {
                printScheduleInTableFormat(solution, problem);
            } else {
                System.out.println("\nFailed to find a feasible schedule.");
                System.out.println(solution.getDiagnosticMessage());
            }
        } catch (Exception e) {
            System.err.println("Error processing " + filename + ": " + e.getMessage());
        }
    }
    
     /**
      * Prints the schedule in the requested table format:
      * - Separate table for each role
      * - Columns: Monday to Sunday
      * - Rows: Employee names
      * - Cells: Time range worked that day (e.g., 6-14, 14-22) or empty
      */
     private static void printScheduleInTableFormat(SchedulingSolution solution, SchedulingProblem problem) {
         // Get all roles
         List<Role> roles = new ArrayList<>(problem.getRoles());
         Collections.sort(roles, Comparator.comparing(Role::getId));
         
         // Days of the week
         String[] days = {"Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ Nhật"};
         
         // For each role, create a table
         for (Role role : roles) {
             System.out.println("\n" + "=".repeat(50));
             System.out.println("BẢNG LỊCH LÀM VIỆC - CHỨC VỤ: " + role.getName());
             System.out.println("=".repeat(50));
             
             // Print header
             System.out.printf("%-20s", "Nhân viên");
             for (String day : days) {
                 System.out.printf("%-12s", day);
             }
             System.out.println();
             System.out.println("-".repeat(100));
             
             // Get employees who have this role, sorted by ID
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
                 System.out.printf("%-20s", emp.getName());
                 
                 // For each day, determine what shift (if any) the employee works
                 for (int dayIdx = 0; dayIdx < 7; dayIdx++) {
                     String shiftInfo = getShiftTimeRangeForEmployeeOnDay(schedule, dayIdx);
                     System.out.printf("%-12s", shiftInfo);
                 }
                 System.out.println();
             }
             
             // Print summary for this role
             System.out.println("-".repeat(100));
             System.out.printf("%-20s", "Tổng ca/ngày");
             for (int dayIdx = 0; dayIdx < 7; dayIdx++) {
                 int count = countEmployeesWorkingOnDay(employeesWithRole, solution, dayIdx);
                 System.out.printf("%-12s", count);
             }
             System.out.println();
         }
     }
     
     /**
      * Gets the time range for an employee's shift on a specific day.
      * Returns the time range (e.g., "6-14") or empty string if off.
      */
     private static String getShiftTimeRangeForEmployeeOnDay(EmployeeSchedule schedule, int dayIndex) {
         if (schedule == null || schedule.getAssignmentsForDay(dayIndex).isEmpty()) {
             return "";
         }
         
         // For simplicity, we show the first assignment (assuming one shift per day)
         // In a more complex model, we might have different shifts on different days
         EmployeeSchedule.ShiftAssignment assignment = schedule.getAssignmentsForDay(dayIndex).get(0);
         Shift shift = assignment.getShift();
         int startHour = shift.getStartHour();
         int endHour = startHour + shift.getDuration();
         return String.format("%d-%d", startHour, endHour);
     }
     
     /**
      * Counts how many employees are working on a specific day.
      */
     private static int countEmployeesWorkingOnDay(List<Employee> employees, SchedulingSolution solution, int dayIndex) {
         int count = 0;
         for (Employee emp : employees) {
             EmployeeSchedule schedule = solution.getScheduleForEmployee(emp);
             if (schedule != null && !schedule.getAssignmentsForDay(dayIndex).isEmpty()) {
                 count++;
             }
         }
         return count;
     }
}