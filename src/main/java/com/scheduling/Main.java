package com.scheduling;

import com.scheduling.model.*;
import com.scheduling.util.DataLoader;
import com.scheduling.util.DataExporter;

/**
 * Main application class for the staff scheduling system.
 */
public class Main {
    public static void main(String[] args) {
        System.out.println("Welcome to the Staff Scheduling Application!");
        
        for (int i = 1; i <= 2; i++) {
            String filename = String.format("test_case_%d.json", i);
            processSchedule(filename, String.format("Test Case %d", i));
        }

//        processSchedule("test_case_1.json", "Test Case 1");
    }
    
    private static void processSchedule(String filename, String title) {
        System.out.println("\n" + "=".repeat(120));
        System.out.println(title);
        System.out.println("=".repeat(120));
        
        try {
            SchedulingProblem problem = DataLoader.loadFromJson(filename);
            var solver = new com.scheduling.solver.SchedulingSolver(problem, 10000);
            var solution = solver.solve();

            System.out.println("Status: " + solution.getSolverStatus());
            System.out.println("Feasible: " + solution.isFeasible());
            System.out.println("Total Working Hours: " + (int)solution.getObjectiveValue());
            System.out.println("Solving Time: " + solution.getSolvingTimeMs() + " ms");
            
            if (solution.isFeasible()) {
                DataExporter.printScheduleInTableFormat(solution, problem);
                if (solution.getDiagnosticMessage() != null && !solution.getDiagnosticMessage().isBlank()) {
                    System.out.println("\n" + solution.getDiagnosticMessage());
                }
            } else {
                System.out.println("\nFailed to find a feasible schedule.");
                System.out.println(solution.getDiagnosticMessage());
            }
        } catch (Exception e) {
            System.err.println("Error processing " + filename + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
}
