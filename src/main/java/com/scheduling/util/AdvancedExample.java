package com.scheduling.util;

import java.util.List;

import com.scheduling.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.scheduling.solver.SchedulingSolver;

/**
 * 1 CỬA HÀNG FASTFOOD CÓ KHOẢNG 30-40 (Nhân viên) tùy vào quy mô cửa hàng được chia ca với thời gian làm việc từ 6-24,
 * được chia ca với mỗi ca tối thiểu từ 5-8 tiếng
 * 2 thu ngân
 * 1 quản lý
 * 2 phục vụ
 * 1 bếp trưởng
 * 3 phụ bếp
 */
public class AdvancedExample {
    private static final Logger logger = LoggerFactory.getLogger(AdvancedExample.class);
    public static SchedulingProblem createProblem() {
        SchedulingProblem problem = new SchedulingProblem();

        // Roles
        Role cashier = new Role("R1", "Cashier", 1);
        Role waiter = new Role("R2", "Waiter", 2);
        Role chef = new Role("R3", "Chef", 1);
        problem.addRole(cashier);
        problem.addRole(waiter);
        problem.addRole(chef);

        // 15 Employees
        for (int i = 1; i <= 15; i++) {
            Employee emp = new Employee("E" + i, "Employee " + i);
            if (i <= 5) emp.addSkill(cashier);       // 5 cashiers
            if (i <= 12) emp.addSkill(waiter);       // 12 waiters (overlap with cashier)
            if (i >= 13) emp.addSkill(chef);         // 3 chefs
            problem.addEmployee(emp);
        }

        // 3 Shifts covering 6-24h
        problem.addShift(new Shift("S1", 6, 8));     // 6-14
        problem.addShift(new Shift("S2", 13, 8));    // 13-21
        problem.addShift(new Shift("S3", 18, 6));    // 18-24

        // Demand - simple (total <= 15 employees)
        for (int hour = 6; hour < 24; hour++) {
            problem.setDemand(cashier, hour, 1);     // 1 cashier
            problem.setDemand(waiter, hour, 2);      // 2 waiters
            problem.setDemand(chef, hour, 1);        // 1 chef
        }

        return problem;
    }

    public static void main(String[] args) {
        logger.info("===== Advanced Scheduling Example =====");

        SchedulingProblem problem = createProblem();
        logger.info("Problem: {}", problem);

        SchedulingSolver solver = new SchedulingSolver(problem, 15000);
        SchedulingSolution solution = solver.solve();

        printResult(solution, problem);
    }

    private static void printResult(SchedulingSolution solution, SchedulingProblem problem) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("ADVANCED SCHEDULING SOLUTION");
        System.out.println("=".repeat(60));
        System.out.println("Status: " + solution.getSolverStatus());
        System.out.println("Feasible: " + solution.isFeasible());
        System.out.println("Total Hours: " + (int)solution.getObjectiveValue());
        System.out.println("Time: " + solution.getSolvingTimeMs() + "ms");

        if (solution.isFeasible()) {
            System.out.println("\n--- STATISTICS ---");
            int assigned = solution.getSchedules().size();
            System.out.println("Employees Assigned: " + assigned + " / " + problem.getEmployees().size());

            int minH = Integer.MAX_VALUE, maxH = 0;
            double totalH = 0;
            for (var sch : solution.getSchedules().values()) {
                int h = sch.getTotalHours();
                totalH += h;
                minH = Math.min(minH, h);
                maxH = Math.max(maxH, h);
            }

            System.out.println("Total Hours: " + (int)totalH);
            System.out.println("Avg/Employee: " + String.format("%.1f", totalH / assigned));
            System.out.println("Min/Max: " + minH + " / " + maxH);

            System.out.println("\n--- SAMPLE SCHEDULES (first 5) ---");
            int count = 0;
            for (Employee emp : problem.getEmployees()) {
                if (count >= 5) break;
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
        } else {
            System.out.println("No feasible solution!");
        }
        System.out.println("=".repeat(60) + "\n");
    }
}
