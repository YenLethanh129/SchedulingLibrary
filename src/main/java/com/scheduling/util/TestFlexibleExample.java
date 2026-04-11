package com.scheduling.util;

import java.util.List;

import com.scheduling.model.SchedulingProblem;
import com.scheduling.model.SchedulingSolution;
import com.scheduling.model.Shift;
import com.scheduling.solver.SchedulingSolver;

public class TestFlexibleExample {
    public static void main(String[] args) throws Exception {
        System.out.println("===== Testing Flexible Shift Creation =====");
        
        // Load problem from our flexible test case
        SchedulingProblem problem = com.scheduling.util.DataLoader.loadFromJson("test_flexible.json");
        System.out.println("Problem loaded: " + problem);
        System.out.println("Employees: " + problem.getEmployees().size());
        System.out.println("Roles: " + problem.getRoles().size());
        System.out.println("Shifts: " + problem.getShifts().size());
        for (Shift shift : problem.getShifts()) {
            System.out.println("  Shift " + shift.getId() + ": " + shift.getStartHour() + "-" + (shift.getStartHour() + shift.getDuration()) + "h");
        }
        
        // Solve the problem
        SchedulingSolver solver = new SchedulingSolver(problem);
        SchedulingSolution solution = solver.solve();
        
         // Display results
         System.out.println("\n===== RESULTS =====");
         System.out.println("Status: " + solution.getSolverStatus());
         System.out.println("Feasible: " + solution.isFeasible());
         System.out.println("Total Working Hours: " + solution.getObjectiveValue());
         System.out.println("Solving Time: " + solution.getSolvingTimeMs() + "ms\n");
         
         System.out.println("ASSIGNMENTS:");
         solution.getSchedules().forEach((emp, schedule) -> {
             System.out.println(emp.getName() + " (ID: " + emp.getId() + "):");
             System.out.println("  Availability (Monday): " + emp.getAvailabilityStart(0) + "-" + emp.getAvailabilityEnd(0));
             // Flatten assignments from all days for display
             schedule.getAssignmentsByDay().values().stream()
                     .flatMap(List::stream)
                     .forEach(assignment -> {
                         System.out.println("  - Shift " + assignment.getShift().getId() + ": " + 
                                    assignment.getRole().getName() + " [" + 
                                    assignment.getShift().getStartHour() + "-" + 
                                    (assignment.getShift().getStartHour() + assignment.getShift().getDuration()) + 
                                    "h]");
                     });
             System.out.println("  Total Hours: " + schedule.getTotalHours());
             System.out.println();
         });
    }
}