package com.scheduling.util;

import java.util.List;

import com.scheduling.model.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.scheduling.model.Employee;
import com.scheduling.model.SchedulingProblem;
import com.scheduling.model.Shift;

import com.scheduling.model.EmployeeSchedule;
import com.scheduling.model.SchedulingSolution;
import com.scheduling.solver.SchedulingSolver;

/**
 * Ví dụ đơn giản nhất: 3 nhân viên, 2 vai trò, 1 ca
 */
public class SimpleExample {
    private static final Logger logger = LoggerFactory.getLogger(SimpleExample.class);

    public static void main(String[] args) {
        logger.info("=== Simple Scheduling Example ===");

        // Tạo bài toán đơn giản
        SchedulingProblem problem = new SchedulingProblem();

        // 2 vai trò
        Role cashier = new Role("R1", "Cashier", 1);
        Role waiter = new Role("R2", "Waiter", 1);
        problem.addRole(cashier);
        problem.addRole(waiter);

        // 3 nhân viên (mỗi người có 1 kỹ năng)
        Employee emp1 = new Employee("E1", "Alice");
        emp1.addSkill(cashier);
        problem.addEmployee(emp1);

        Employee emp2 = new Employee("E2", "Bob");
        emp2.addSkill(waiter);
        problem.addEmployee(emp2);

        Employee emp3 = new Employee("E3", "Charlie");
        emp3.addSkill(waiter);  // Charlie cũng có thể phục vụ
        problem.addEmployee(emp3);

        // 1 ca làm việc: 9h-17h (8 tiếng)
        Shift morning = new Shift("S1", 9, 8);
        problem.addShift(morning);

        // Nhu cầu đơn giản: 1 thu ngân, 1 phục vụ mỗi giờ từ 9-17h
        for (int hour = 9; hour < 17; hour++) {
            problem.setDemand(cashier, hour, 1);
            problem.setDemand(waiter, hour, 1);
        }

        logger.info("Problem: {} employees, {} roles, {} shifts", 
                    problem.getEmployees().size(),
                    problem.getRoles().size(), 
                    problem.getShifts().size());

        // Giải bài toán
        SchedulingSolver solver = new SchedulingSolver(problem, 5000);
        logger.info("Solving...");
        SchedulingSolution solution = solver.solve();

        // In kết quả
        printResult(solution, problem);
    }

    private static void printResult(SchedulingSolution solution, SchedulingProblem problem) {
        System.out.println("\n========== RESULT ==========");
        System.out.println("Status: " + solution.getSolverStatus());
        System.out.println("Feasible: " + solution.isFeasible());
        System.out.println("Total working hours: " + (int)solution.getObjectiveValue());
        System.out.println("Solving time: " + solution.getSolvingTimeMs() + " ms");

         if (solution.isFeasible()) {
             System.out.println("\n--- Assignments ---");
             for (Employee emp : problem.getEmployees()) {
                 EmployeeSchedule schedule = solution.getSchedules().get(emp);
                 if (schedule != null) {
                     System.out.println(emp.getName() + ":");
                     // Flatten assignments from all days for display
                     schedule.getAssignmentsByDay().values().stream()
                             .flatMap(List::stream)
                             .forEach(assign -> {
                                 System.out.println("  - " + assign.getShift().getId() + " (" + 
                                          assign.getShift().getStartHour() + "-" + 
                                          (assign.getShift().getStartHour() + assign.getShift().getDuration()) + ") as " + 
                                          assign.getRole().getName());
                             });
                 }
             }
         }
        System.out.println("============================\n");
    }
}
