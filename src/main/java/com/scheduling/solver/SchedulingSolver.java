package com.scheduling.solver;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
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

        // Lần 1: giải strict (hard demand)
        SolveContext strictCtx = solveInternal(false);
        long solvingTime = System.currentTimeMillis() - startTime;

        logger.info("Solver finished with status: {} (Time: {} ms)", strictCtx.status, solvingTime);

        // Nếu strict feasible/optimal thì trả luôn
        if (strictCtx.status == MPSolver.ResultStatus.OPTIMAL || strictCtx.status == MPSolver.ResultStatus.FEASIBLE) {
            return buildSolution(strictCtx.solver, strictCtx.variables, strictCtx.status, solvingTime);
        }

        // Fallback: giải soft demand để vẫn lấy lịch tốt nhất có thể
        logger.warn("Strict scheduling infeasible. Falling back to SOFT demand model...");
        SolveContext softCtx = solveInternal(true);
        long totalSolvingTime = System.currentTimeMillis() - startTime;
        logger.info("Soft solver finished with status: {} (Time: {} ms)", softCtx.status, totalSolvingTime);

        SchedulingSolution solution = buildSolution(softCtx.solver, softCtx.variables, softCtx.status, totalSolvingTime);

        // Gắn notification thiếu ca nếu dùng soft demand
        String shortageNotification = buildShortageNotification(softCtx);
        if (!shortageNotification.isBlank()) {
            solution.setDiagnosticMessage(shortageNotification);
        }

        return solution;
    }

    private static class SolveContext {
        MPSolver solver;
        Map<String, Map<String, Map<String, MPVariable>>> variables;
        MPSolver.ResultStatus status;
        Map<String, MPVariable> shortageVars; // chỉ dùng ở soft demand
    }

    private SolveContext solveInternal(boolean softDemand) {
        SolveContext ctx = new SolveContext();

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
        Map<String, MPVariable> shortageVars = new HashMap<>();
        if (softDemand) {
            // SOFT mode: bỏ hard demand, chỉ giữ shift limit + skill
            buildNonDemandConstraints(solver, variables);
            addSoftDemandConstraints(solver, variables, shortageVars);
            addShortagePenaltyToObjective(solver, shortageVars);
            logger.debug("Soft constraints built (shift limit + skill + soft demand)");
        } else {
            // STRICT mode: dùng full constraints (bao gồm hard demand)
            buildConstraints(solver, variables);
            logger.debug("Constraints built");
        }

        // Cấu hình thời gian giải
        solver.setTimeLimit(timeLimitMs);
        logger.info("Time limit set to {} ms", timeLimitMs);

        // Gọi solver
        MPSolver.ResultStatus status = solver.solve();

        ctx.solver = solver;
        ctx.variables = variables;
        ctx.status = status;
        ctx.shortageVars = shortageVars;
        return ctx;
    }

    /**
     * Soft demand: cho phép thiếu ca bằng biến shortage >= 0
     * Σ assignment + shortage >= demand
     */
    private void addSoftDemandConstraints(
            MPSolver solver,
            Map<String, Map<String, Map<String, MPVariable>>> variables,
            Map<String, MPVariable> shortageVars) {

        for (Role role : problem.getRoles()) {
            for (int day = 0; day < 7; day++) {
                for (int hour = 0; hour < 24; hour++) {
                    int demand = problem.getDemand(role, hour);
                    if (demand <= 0) continue;

                    String key = role.getId() + "_d" + day + "_h" + hour;
                    MPVariable shortage = solver.makeNumVar(0.0, Double.POSITIVE_INFINITY, "shortage_" + key);
                    shortageVars.put(key, shortage);

                    MPConstraint c = solver.makeConstraint(
                            demand,
                            Double.POSITIVE_INFINITY,
                            "soft_demand_" + key
                    );

                    for (Employee emp : problem.getEmployees()) {
                        String empId = emp.getId();
                        for (Shift shift : problem.getShifts()) {
                            if (shift.getDayOfWeek() != day) continue;
                            if (!shift.covers(hour)) continue;

                            Map<String, Map<String, MPVariable>> empMap = variables.get(empId);
                            if (empMap == null) continue;
                            Map<String, MPVariable> roleMap = empMap.get(shift.getId());
                            if (roleMap == null) continue;
                            MPVariable x = roleMap.get(role.getId());
                            if (x != null) {
                                c.setCoefficient(x, 1.0);
                            }
                        }
                    }

                    c.setCoefficient(shortage, 1.0);
                }
            }
        }
    }

    private void addShortagePenaltyToObjective(MPSolver solver, Map<String, MPVariable> shortageVars) {
        MPObjective objective = solver.objective();
        // Penalty đủ lớn để ưu tiên lấp thiếu ca trước khi tối ưu giờ làm
        final double SHORTAGE_PENALTY = 1000.0;
        for (MPVariable shortage : shortageVars.values()) {
            objective.setCoefficient(shortage, SHORTAGE_PENALTY);
        }
    }

    private String buildShortageNotification(SolveContext ctx) {
        if (ctx.shortageVars == null || ctx.shortageVars.isEmpty()) {
            return "";
        }

        String[] days = {"Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ Nhật"};
        StringBuilder sb = new StringBuilder();
        sb.append("\nTHIẾU CA (SOFT DEMAND):\n");

        Map<String, Map<Integer, List<int[]>>> roleDayShortages = new LinkedHashMap<>();

        for (Role role : problem.getRoles()) {
            roleDayShortages.put(role.getId(), new LinkedHashMap<>());
            for (int day = 0; day < 7; day++) {
                List<int[]> hourlyMiss = new ArrayList<>();

                for (int hour = 0; hour < 24; hour++) {
                    int demand = problem.getDemand(role, hour);
                    if (demand <= 0) continue;

                    String key = role.getId() + "_d" + day + "_h" + hour;
                    MPVariable shortage = ctx.shortageVars.get(key);
                    if (shortage == null) continue;

                    double miss = shortage.solutionValue();
                    if (miss > 1e-6) {
                        hourlyMiss.add(new int[]{hour, hour + 1, (int) Math.round(miss)});
                    }
                }

                if (!hourlyMiss.isEmpty()) {
                    List<int[]> ranges = mergeConsecutiveHours(hourlyMiss);
                    roleDayShortages.get(role.getId()).put(day, ranges);
                }
            }
        }

        int count = 0;
        for (Map.Entry<String, Map<Integer, List<int[]>>> roleEntry : roleDayShortages.entrySet()) {
            Role role = problem.getRoles().stream().filter(r -> r.getId().equals(roleEntry.getKey())).findFirst().orElse(null);
            if (role == null) continue;

            for (int day = 0; day < 7; day++) {
                List<int[]> ranges = roleEntry.getValue().get(day);
                if (ranges == null || ranges.isEmpty()) continue;

                List<String> rangeStrings = new ArrayList<>();
                int maxMiss = 0;
                for (int[] range : ranges) {
                    rangeStrings.add(String.format("%02d:00-%02d:00", range[0], range[1]));
                    maxMiss = Math.max(maxMiss, range[2]);
                }

                if (!rangeStrings.isEmpty()) {
                    count++;
                    sb.append(String.format("- %s | %s | %s | thiếu %d người\n",
                            role.getName(), days[day], String.join(", ", rangeStrings), maxMiss));
                }
            }
        }

        if (count == 0) {
            sb.append("- Không có thiếu ca\n");
        }

        return sb.toString();
    }

    private List<int[]> mergeConsecutiveHours(List<int[]> hourlyMiss) {
        if (hourlyMiss.isEmpty()) return new ArrayList<>();

        List<int[]> sorted = new ArrayList<>(hourlyMiss);
        sorted.sort((a, b) -> Integer.compare(a[0], b[0]));

        List<int[]> ranges = new ArrayList<>();
        int startHour = sorted.get(0)[0];
        int endHour = sorted.get(0)[1];
        int maxMiss = sorted.get(0)[2];

        for (int i = 1; i < sorted.size(); i++) {
            int h = sorted.get(i)[0];
            int miss = sorted.get(i)[2];

            if (h == endHour) {
                endHour = sorted.get(i)[1];
                maxMiss = Math.max(maxMiss, miss);
            } else {
                ranges.add(new int[]{startHour, endHour, maxMiss});
                startHour = h;
                endHour = sorted.get(i)[1];
                maxMiss = miss;
            }
        }
        ranges.add(new int[]{startHour, endHour, maxMiss});

        return ranges;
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

                // Chỉ tạo biến cho ca mà nhân viên thực sự có thể làm (giờ rảnh + ownership FLEX)
                if (!isShiftAssignableToEmployee(emp, shift)) {
                    shiftMap.put(shift.getId(), roleMap);
                    continue;
                }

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
     * Kiểm tra ca có thể gán cho nhân viên hay không theo:
     * 1) ownership của FLEX shift (FLEX của ai chỉ người đó dùng)
     * 2) giờ rảnh trong ngày tương ứng (CHỈ CẦN KHỚP TỐI THIỂU 4 TIẾNG)
     */
    private boolean isShiftAssignableToEmployee(Employee emp, Shift shift) {
        String shiftId = shift.getId();

        // 1. FLEX_<empId>_... chỉ được gán cho đúng nhân viên đó
        if (shiftId.startsWith("FLEX_") && !shiftId.startsWith("FLEX_" + emp.getId() + "_")) {
            return false;
        }

        int dayOfWeek = shift.getDayOfWeek();
        if (dayOfWeek < 0 || dayOfWeek > 6) {
            // Trường hợp legacy shift không có day cụ thể: mặc định kiểm tra theo Thứ 2
            dayOfWeek = 0;
        }

        int empStart = emp.getAvailabilityStart(dayOfWeek);
        int empEnd = emp.getAvailabilityEnd(dayOfWeek);

        int shiftStart = shift.getStartHour();
        int shiftEnd = shiftStart + shift.getDuration();

        // 2. TÍNH TOÁN LINH HOẠT: Tính thời gian giao nhau giữa ca và giờ rảnh
        int overlapStart = Math.max(shiftStart, empStart);
        int overlapEnd = Math.min(shiftEnd, empEnd);

        // Ràng buộc linh hoạt: Nhân viên phải cover được ít nhất 4 tiếng của ca đó
        int requiredOverlap = Math.min(5, shift.getDuration());
        if (overlapEnd - overlapStart < requiredOverlap) {
            return false; // Không khớp đủ thời gian tối thiểu -> Bỏ qua
        }

        return true;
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
     * Xây dựng tất cả các ràng buộc strict.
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
     * Xây dựng các ràng buộc không bao gồm demand hard.
     */
    private void buildNonDemandConstraints(
            MPSolver solver,
            Map<String, Map<String, Map<String, MPVariable>>> variables) {

        ConstraintBuilder.buildShiftLimitConstraints(solver, problem, variables);
        logger.debug("Shift limit constraints built");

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
                                  // Get day from shift's dayOfWeek field
                                  int dayOfWeek = shift.getDayOfWeek();
                                  if (dayOfWeek == -1) {
                                      // If shift applies to all days, default to Monday (0)
                                      dayOfWeek = 0;
                                  }
                                  schedule.addAssignment(dayOfWeek, shift, role);
                              }
                         }
                     }
                 }

                  // Chỉ thêm nếu nhân viên có ít nhất 1 ca
                  if (schedule.getAssignmentsByDay().values().stream()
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
