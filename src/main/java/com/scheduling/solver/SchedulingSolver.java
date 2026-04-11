package com.scheduling.solver;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.scheduling.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.ortools.Loader;
import com.google.ortools.linearsolver.*;

import com.scheduling.constraint.ConstraintBuilder;
import com.scheduling.util.SchedulingDiagnostics;

/**
 * Công cụ giải bài toán xếp lịch nhân viên sử dụng Integer Linear Programming (ILP).
 *
 * Mô hình toán học:
 * - Minimize: Z = Σ_e Σ_s Σ_r (C_s * X[e,s,r])
 * - Constraints:
 *   1. Nhu cầu nhân sự: Σ_e Σ_s (X[e,s,r] * W[s,t]) >= D[r,t]
 *   2. Giới hạn ca: Σ_s Σ_r X[e,s,r] <= 1
 *   3. Ràng buộc kỹ năng: X[e,s,r] <= A[e,r]
 *   4. Nhị phân: X[e,s,r] ∈ {0, 1}
 */
public class SchedulingSolver {
    private static final Logger logger = LoggerFactory.getLogger(SchedulingSolver.class);
    private static final long DEFAULT_TIME_LIMIT_MS = 10000;  // 10 giây

    static {
        Loader.loadNativeLibraries();
    }

    private SchedulingProblem problem;
    private long timeLimitMs;

    public SchedulingSolver(SchedulingProblem problem) {
        this(problem, DEFAULT_TIME_LIMIT_MS);
    }

    public SchedulingSolver(SchedulingProblem problem, long timeLimitMs) {
        this.problem = Objects.requireNonNull(problem, "Problem cannot be null");
        this.timeLimitMs = timeLimitMs;

        if (!problem.isValid()) {
            throw new IllegalArgumentException("Problem is not valid (missing employees, roles, shifts, or demand)");
        }
    }

    /**
     * Giải bài toán xếp lịch.
     */
    public SchedulingSolution solve() {
        logger.info("Starting scheduling solver with problem: {}", problem);

        long startTime = System.currentTimeMillis();

        // Khởi tạo solver
        MPSolver solver = MPSolver.createSolver("SCIP");
        if (solver == null) {
            logger.error("Solver SCIP is not available. Trying CBC...");
            solver = MPSolver.createSolver("CBC");
        }
        if (solver == null) {
            throw new RuntimeException("No suitable solver found");
        }

        // Tạo biến quyết định: X[e,s,r]
        Map<String, Map<String, Map<String, MPVariable>>> variables = createVariables(solver);
        logger.debug("Created {} variables", countVariables(variables));

        // Xây dựng hàm mục tiêu
        buildObjectiveFunction(solver, variables);
        logger.debug("Objective function built: Minimize total working hours");

        // Xây dựng các ràng buộc
        buildConstraints(solver, variables);
        logger.debug("Constraints built");

        // Cấu hình thời gian giải
        solver.setTimeLimit(timeLimitMs);
        logger.info("Time limit set to {} ms", timeLimitMs);

        // Gọi solver
        MPSolver.ResultStatus status = solver.solve();
        long solvingTime = System.currentTimeMillis() - startTime;

        logger.info("Solver finished with status: {} (Time: {} ms)", status, solvingTime);

        // Xây dựng kết quả
        SchedulingSolution solution = buildSolution(solver, variables, status, solvingTime);

        // Thêm diagnostics nếu không feasible
        if (!solution.isFeasible()) {
            logger.warn("Scheduling failed! Generating diagnostic report...");
            SchedulingDiagnostics.DiagnosticReport report = SchedulingDiagnostics.analyze(problem);
            logger.warn("Diagnostic issues found: {}", report.getIssues().size());
            for (String issue : report.getIssues()) {
                logger.warn("  - {}", issue);
            }
            solution.setDiagnosticMessage(report.toString());
        }

        return solution;
    }

    /**
     * Tạo các biến quyết định nhị phân X[e,s,r].
     */
    private Map<String, Map<String, Map<String, MPVariable>>> createVariables(MPSolver solver) {
        Map<String, Map<String, Map<String, MPVariable>>> variables = new HashMap<>();

        for (Employee emp : problem.getEmployees()) {
            Map<String, Map<String, MPVariable>> shiftMap = new HashMap<>();

            for (Shift shift : problem.getShifts()) {
                Map<String, MPVariable> roleMap = new HashMap<>();

                for (Role role : problem.getRoles()) {
                    // Chỉ tạo biến nếu nhân viên có kỹ năng
                    if (emp.hasSkill(role)) {
                        String varName = String.format("X[%s,%s,%s]", emp.getId(), shift.getId(), role.getId());
                        MPVariable var = solver.makeBoolVar(varName);
                        roleMap.put(role.getId(), var);
                    }
                }

                shiftMap.put(shift.getId(), roleMap);
            }

            variables.put(emp.getId(), shiftMap);
        }

        return variables;
    }

    /**
     * Xây dựng hàm mục tiêu: Minimize Z = Σ_e Σ_s Σ_r (C_s * X[e,s,r])
     */
    private void buildObjectiveFunction(
            MPSolver solver,
            Map<String, Map<String, Map<String, MPVariable>>> variables) {

        MPObjective objective = solver.objective();

        for (Employee emp : problem.getEmployees()) {
            for (Shift shift : problem.getShifts()) {
                for (Role role : problem.getRoles()) {
                    if (variables.containsKey(emp.getId()) &&
                            variables.get(emp.getId()).containsKey(shift.getId()) &&
                            variables.get(emp.getId()).get(shift.getId()).containsKey(role.getId())) {

                        MPVariable var = variables.get(emp.getId())
                                .get(shift.getId())
                                .get(role.getId());
                        double coefficient = shift.getDuration();  // C_s
                        objective.setCoefficient(var, coefficient);
                    }
                }
            }
        }

        objective.setMinimization();
    }

    /**
     * Xây dựng tất cả các ràng buộc.
     */
    private void buildConstraints(
            MPSolver solver,
            Map<String, Map<String, Map<String, MPVariable>>> variables) {

        // Ràng buộc 1: Đáp ứng nhu cầu nhân sự
        ConstraintBuilder.buildDemandConstraints(solver, problem, variables);
        logger.debug("Demand constraints built");

        // Ràng buộc 2: Giới hạn ca làm việc
        ConstraintBuilder.buildShiftLimitConstraints(solver, problem, variables);
        logger.debug("Shift limit constraints built");

        // Ràng buộc 3: Ràng buộc kỹ năng
        ConstraintBuilder.buildSkillConstraints(solver, problem, variables);
        logger.debug("Skill constraints built");
    }

    /**
     * Xây dựng kết quả từ lời giải của solver.
     */
    private SchedulingSolution buildSolution(
            MPSolver solver,
            Map<String, Map<String, Map<String, MPVariable>>> variables,
            MPSolver.ResultStatus status,
            long solvingTime) {

        Map<Employee, EmployeeSchedule> schedules = new HashMap<>();
        boolean isFeasible = false;
        double objectiveValue = 0;

        if (status == MPSolver.ResultStatus.OPTIMAL || status == MPSolver.ResultStatus.FEASIBLE) {
            isFeasible = true;
            objectiveValue = solver.objective().value();

             // Trích xuất lưu lịch từ kết quả
             for (Employee emp : problem.getEmployees()) {
                 EmployeeSchedule schedule = new EmployeeSchedule(emp);

                 for (Shift shift : problem.getShifts()) {
                     for (Role role : problem.getRoles()) {
                         if (variables.containsKey(emp.getId()) &&
                                 variables.get(emp.getId()).containsKey(shift.getId()) &&
                                 variables.get(emp.getId()).get(shift.getId()).containsKey(role.getId())) {

                             MPVariable var = variables.get(emp.getId())
                                     .get(shift.getId())
                                     .get(role.getId());

                             // Nếu biến = 1, nhân viên được phân công
                             if (var.solutionValue() > 0.5) {
                                 // Extract day from shift ID if it follows the pattern FLEX_*_dayX_*
                                 int dayOfWeek = 0; // Default to Monday (0)
                                 String shiftId = shift.getId();
                                 if (shiftId.contains("_day")) {
                                     try {
                                         String[] parts = shiftId.split("_day");
                                         if (parts.length > 1) {
                                             String dayPart = parts[1].split("_")[0];
                                             dayOfWeek = Integer.parseInt(dayPart);
                                         }
                                     } catch (Exception e) {
                                         // If parsing fails, keep default day 0
                                     }
                                 }
                                 schedule.addAssignment(dayOfWeek, shift, role);
                             }
                         }
                     }
                 }

                 // Chỉ thêm nếu nhân viên có ít nhất 1 ca
                 if (!schedule.getAssignmentsByDay().values().stream()
                         .flatMap(List::stream)
                         .findAny()
                         .isPresent()) {
                     schedules.put(emp, schedule);
                 }
             }
        }

        String statusString = mapStatusToString(status);
        return new SchedulingSolution(objectiveValue, schedules, isFeasible, statusString, solvingTime);
    }

    private String mapStatusToString(MPSolver.ResultStatus status) {
        return switch (status) {
            case OPTIMAL -> "OPTIMAL";
            case FEASIBLE -> "FEASIBLE";
            case INFEASIBLE -> "INFEASIBLE";
            case NOT_SOLVED -> "NOT_SOLVED";
            default -> "NOT_SOLVED";
        };
    }

    private int countVariables(Map<String, Map<String, Map<String, MPVariable>>> variables) {
        return variables.values().stream()
                .mapToInt(shiftMap -> shiftMap.values().stream()
                        .mapToInt(Map::size)
                        .sum())
                .sum();
    }

    public void setTimeLimit(long timeLimitMs) {
        this.timeLimitMs = timeLimitMs;
    }
}
