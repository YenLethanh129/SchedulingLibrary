package com.scheduling.util;

import com.scheduling.model.*;
import com.scheduling.solver.SchedulingSolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DiagnosticsDemo {
    private static final Logger logger = LoggerFactory.getLogger(DiagnosticsDemo.class);

    public static void main(String[] args) {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("   TEST 1: PROBLEM WITH SKILL GAP");
        System.out.println("═".repeat(60) + "\n");

        testSkillGap();

        System.out.println("\n" + "═".repeat(60));
        System.out.println("   TEST 2: PROBLEM WITH INSUFFICIENT EMPLOYEES");
        System.out.println("═".repeat(60) + "\n");

        testInsufficientEmployees();

        System.out.println("\n" + "═".repeat(60));
        System.out.println("   TEST 3: PROBLEM WITH SHIFT COVERAGE GAP");
        System.out.println("═".repeat(60) + "\n");

        testShiftCoverageGap();
    }

    private static void testSkillGap() {
        SchedulingProblem problem = new SchedulingProblem();

        Role chef = new Role("R1", "Chef", 3);
        problem.addRole(chef);

        Employee emp1 = new Employee("E1", "Alice");
        emp1.addSkill(chef);
        problem.addEmployee(emp1);

        problem.addShift(new Shift("S1", 6, 8));
        problem.addShift(new Shift("S2", 14, 8));

        for (int h = 6; h < 22; h++) {
            problem.setDemand(chef, h, 3);
        }

        runSolver(problem);
    }

    private static void testInsufficientEmployees() {
        SchedulingProblem problem = new SchedulingProblem();

        Role cashier = new Role("R1", "Cashier", 1);
        problem.addRole(cashier);

        for (int i = 1; i <= 2; i++) {
            Employee emp = new Employee("E" + i, "Employee " + i);
            emp.addSkill(cashier);
            problem.addEmployee(emp);
        }

        problem.addShift(new Shift("S1", 6, 8));

        for (int h = 6; h < 22; h++) {
            problem.setDemand(cashier, h, 5);
        }

        runSolver(problem);
    }

    private static void testShiftCoverageGap() {
        SchedulingProblem problem = new SchedulingProblem();

        Role cashier = new Role("R1", "Cashier", 2);
        problem.addRole(cashier);

        for (int i = 1; i <= 10; i++) {
            Employee emp = new Employee("E" + i, "Employee " + i);
            emp.addSkill(cashier);
            problem.addEmployee(emp);
        }

        problem.addShift(new Shift("S1", 8, 5));

        for (int h = 6; h < 10; h++) {
            problem.setDemand(cashier, h, 2);
        }

        runSolver(problem);
    }

    private static void runSolver(SchedulingProblem problem) {
        SchedulingDiagnostics.DiagnosticReport report = SchedulingDiagnostics.analyze(problem);
        System.out.println(report);

        SchedulingSolver solver = new SchedulingSolver(problem, 5000);
        SchedulingSolution solution = solver.solve();

        System.out.println(solution.getDiagnosticMessage() != null ? solution.getDiagnosticMessage() : "");
    }
}
