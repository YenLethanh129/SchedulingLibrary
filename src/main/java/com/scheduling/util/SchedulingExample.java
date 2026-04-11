package com.scheduling.util;

import java.util.List;

import com.scheduling.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.scheduling.solver.SchedulingSolver;

/**
 * Ví dụ cơ bản: Xếp lịch với 10 nhân viên, 2 vai trò, demand đơn giản.
 */
public class SchedulingExample {
    private static final Logger logger = LoggerFactory.getLogger(SchedulingExample.class);

    public static void main(String[] args) {
        logger.info("===== Staff Scheduling Example =====");

        // Tạo bài toán
        SchedulingProblem problem = createProblem();
        logger.info("Problem: {}", problem);

        // Giải
        SchedulingSolver solver = new SchedulingSolver(problem, 10000);
        SchedulingSolution solution = solver.solve();

        // In kết quả
        printSolution(solution, problem);
    }

    private static SchedulingProblem createProblem() {
        SchedulingProblem problem = new SchedulingProblem();

        // 2 vai trò
        Role cashier = new Role("R1", "Cashier", 1);
        Role waiter = new Role("R2", "Waiter", 2);
        problem.addRole(cashier);
        problem.addRole(waiter);

        // 10 nhân viên
        for (int i = 1; i <= 10; i++) {
            Employee emp = new Employee("E" + i, "Employee " + i);
            if (i <= 5) {
                emp.addSkill(cashier);
            } else {
                emp.addSkill(waiter);
            }
            problem.addEmployee(emp);
        }

        // 2 ca
        problem.addShift(new Shift("S1", 6, 8));   // 6-14
        problem.addShift(new Shift("S2", 14, 8));  // 14-22

        // Nhu cầu
        for (int hour = 6; hour < 22; hour++) {
            problem.setDemand(cashier, hour, 1);
            problem.setDemand(waiter, hour, 2);
        }

        return problem;
    }

    private static void printSolution(SchedulingSolution solution, SchedulingProblem problem) {
        System.out.println("\n" + "=".repeat(50));
        System.out.println("RESULT");
        System.out.println("=".repeat(50));
        System.out.println("Status: " + solution.getSolverStatus());
        System.out.println("Feasible: " + solution.isFeasible());
        System.out.println("Total Hours: " + (int)solution.getObjectiveValue());
        System.out.println("Time: " + solution.getSolvingTimeMs() + "ms");

          if (solution.isFeasible()) {
              System.out.println("\nASSIGNMENTS:");
              int count = 0;
              for (Employee emp : problem.getEmployees()) {
                  EmployeeSchedule sched = solution.getSchedules().get(emp);
                  if (sched != null) {
                      System.out.println(emp.getName() + ":");
                      // Flatten assignments from all days for display
                      sched.getAssignmentsByDay().values().stream()
                              .flatMap(List::stream)
                              .forEach(a -> {
                                  System.out.println("  - " + a.getShift().getId() + ": " + a.getRole().getName());
                              });
                      count++;
                  }
              }
              System.out.println("\nAssigned: " + count + " employees");
          } else {
              System.out.println("No feasible solution!");
          }
          System.out.println("=".repeat(50) + "\n");
    }
}
