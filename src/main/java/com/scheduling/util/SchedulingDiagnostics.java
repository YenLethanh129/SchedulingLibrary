package com.scheduling.util;

import com.scheduling.model.*;

import java.util.*;

public class SchedulingDiagnostics {

    public static class DiagnosticReport {
        private final boolean isFeasible;
        private final List<String> issues;
        private final Map<String, Object> statistics;

        public DiagnosticReport(boolean isFeasible, List<String> issues, Map<String, Object> statistics) {
            this.isFeasible = isFeasible;
            this.issues = issues;
            this.statistics = statistics;
        }

        public boolean isFeasible() {
            return isFeasible;
        }

        public List<String> getIssues() {
            return issues;
        }

        public Map<String, Object> getStatistics() {
            return statistics;
        }

        public boolean hasIssues() {
            return !issues.isEmpty();
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("═══════════════════════════════════════════════════════════════\n");
            sb.append("                    SCHEDULING DIAGNOSTICS                    \n");
            sb.append("═══════════════════════════════════════════════════════════════\n\n");

            if (isFeasible) {
                sb.append("✓ Status: Problem appears FEASIBLE\n\n");
            } else {
                sb.append("✗ Status: Problem has POTENTIAL ISSUES\n\n");
                sb.append("ISSUES FOUND:\n");
                sb.append("───────────────────────────────────────────────────────────────\n");
                for (int i = 0; i < issues.size(); i++) {
                    sb.append(String.format("  %d. %s\n", i + 1, issues.get(i)));
                }
                sb.append("\n");
            }

            sb.append("STATISTICS:\n");
            sb.append("───────────────────────────────────────────────────────────────\n");
            for (Map.Entry<String, Object> entry : statistics.entrySet()) {
                sb.append(String.format("  • %s: %s\n", entry.getKey(), entry.getValue()));
            }
            sb.append("\n");

            return sb.toString();
        }
    }

    public static DiagnosticReport analyze(SchedulingProblem problem) {
        List<String> issues = new ArrayList<>();
        Map<String, Object> statistics = new LinkedHashMap<>();

        statistics.put("Total Employees", problem.getEmployees().size());
        statistics.put("Total Roles", problem.getRoles().size());
        statistics.put("Total Shifts", problem.getShifts().size());

        analyzeSkillGaps(problem, issues, statistics);
        analyzeDemandCoverage(problem, issues, statistics);
        analyzeEmployeeCapacity(problem, issues, statistics);
        analyzeShiftCoverage(problem, issues, statistics);

        boolean isFeasible = issues.isEmpty();
        return new DiagnosticReport(isFeasible, issues, statistics);
    }

    private static void analyzeSkillGaps(SchedulingProblem problem, List<String> issues, Map<String, Object> statistics) {
        Map<Role, Integer> employeesWithSkill = new HashMap<>();
        Map<Role, Integer> totalDemand = new HashMap<>();

        for (Role role : problem.getRoles()) {
            employeesWithSkill.put(role, 0);
            totalDemand.put(role, 0);
        }

        for (Employee emp : problem.getEmployees()) {
            for (Role role : emp.getSkillSet()) {
                if (problem.getRoles().contains(role)) {
                    employeesWithSkill.merge(role, 1, Integer::sum);
                }
            }
        }

        for (Role role : problem.getRoles()) {
            for (int hour = 0; hour < 24; hour++) {
                totalDemand.merge(role, problem.getDemand(role, hour), Integer::sum);
            }
        }

        int skillGapCount = 0;
        StringBuilder skillIssues = new StringBuilder();
        for (Role role : problem.getRoles()) {
            int empCount = employeesWithSkill.getOrDefault(role, 0);
            int maxDemand = totalDemand.getOrDefault(role, 0);

            if (empCount == 0 && maxDemand > 0) {
                issues.add(String.format("CRITICAL: No employee has skill for role '%s' (ID: %s) but demand = %d",
                        role.getName(), role.getId(), maxDemand));
                skillGapCount++;
            } else if (maxDemand > 0 && empCount < getMaxDemandAtAnyHour(problem, role)) {
                issues.add(String.format("WARNING: Only %d employee(s) can do role '%s', but need %d at peak hour",
                        empCount, role.getName(), getMaxDemandAtAnyHour(problem, role)));
                skillGapCount++;
            }
        }

        statistics.put("Roles with skill gaps", skillGapCount);
        if (skillGapCount > 0) {
            statistics.put("Skill Gap Details", "See issues above");
        }
    }

    private static void analyzeDemandCoverage(SchedulingProblem problem, List<String> issues, Map<String, Object> statistics) {
        Map<String, Integer> uncoveredHours = new HashMap<>();

        for (Role role : problem.getRoles()) {
            List<Integer> unmetHours = new ArrayList<>();

            for (int hour = 0; hour < 24; hour++) {
                int demand = problem.getDemand(role, hour);
                if (demand > 0) {
                    boolean covered = false;
                    for (Shift shift : problem.getShifts()) {
                        if (shift.covers(hour)) {
                            covered = true;
                            break;
                        }
                    }
                    if (!covered) {
                        unmetHours.add(hour);
                    }
                }
            }

            if (!unmetHours.isEmpty()) {
                issues.add(String.format("WARNING: Demand for '%s' at hour(s) %s but no shift covers these hours",
                        role.getName(), formatHours(unmetHours)));
                uncoveredHours.put(role.getName(), unmetHours.size());
            }
        }

        statistics.put("Hours with uncovered demand", uncoveredHours);
    }

    private static void analyzeEmployeeCapacity(SchedulingProblem problem, List<String> issues, Map<String, Object> statistics) {
        int totalDemandPerDay = 0;
        for (Role role : problem.getRoles()) {
            for (int hour = 0; hour < 24; hour++) {
                totalDemandPerDay += problem.getDemand(role, hour);
            }
        }

        int minShiftsNeeded = (int) Math.ceil((double) totalDemandPerDay / 8);
        int maxShiftsPossible = problem.getEmployees().size();

        statistics.put("Total demand (employee-hours)", totalDemandPerDay);
        statistics.put("Min shifts needed (avg 8h each)", minShiftsNeeded);
        statistics.put("Max shifts possible (1 per emp)", maxShiftsPossible);

        if (problem.getEmployees().size() < minShiftsNeeded) {
            issues.add(String.format("CRITICAL: Not enough employees. Need at least %d, but only have %d employees",
                    minShiftsNeeded, problem.getEmployees().size()));
        }
    }

    private static void analyzeShiftCoverage(SchedulingProblem problem, List<String> issues, Map<String, Object> statistics) {
        Set<Integer> allCoveredHours = new HashSet<>();
        for (Shift shift : problem.getShifts()) {
            allCoveredHours.addAll(shift.getCoveredHours());
        }

        List<Integer> hoursWithDemand = new ArrayList<>();
        for (int hour = 0; hour < 24; hour++) {
            for (Role role : problem.getRoles()) {
                if (problem.getDemand(role, hour) > 0) {
                    hoursWithDemand.add(hour);
                    break;
                }
            }
        }

        if (!hoursWithDemand.isEmpty()) {
            int minHour = Collections.min(hoursWithDemand);
            int maxHour = Collections.max(hoursWithDemand);
            Set<Integer> gapHours = new HashSet<>();
            for (int h = minHour; h <= maxHour; h++) {
                if (!allCoveredHours.contains(h) && hoursWithDemand.contains(h)) {
                    gapHours.add(h);
                }
            }

            if (!gapHours.isEmpty()) {
                issues.add(String.format("WARNING: Hours %s have demand but are not covered by any shift",
                        formatHours(new ArrayList<>(gapHours))));
            }

            statistics.put("Business hours", minHour + ":00 - " + maxHour + ":00");
            statistics.put("Shift covered hours", allCoveredHours.isEmpty() ? "None" : formatHours(new ArrayList<>(allCoveredHours)));
        }

        for (Shift shift : problem.getShifts()) {
            if (shift.getDuration() < 5 || shift.getDuration() > 8) {
                issues.add(String.format("WARNING: Shift '%s' has invalid duration %d hours (must be 5-8)",
                        shift.getId(), shift.getDuration()));
            }
        }
    }

    private static int getMaxDemandAtAnyHour(SchedulingProblem problem, Role role) {
        int max = 0;
        for (int hour = 0; hour < 24; hour++) {
            max = Math.max(max, problem.getDemand(role, hour));
        }
        return max;
    }

    private static String formatHours(List<Integer> hours) {
        if (hours.isEmpty()) return "none";
        Collections.sort(hours);
        List<String> ranges = new ArrayList<>();
        int start = hours.get(0);
        int prev = start;

        for (int i = 1; i < hours.size(); i++) {
            int current = hours.get(i);
            if (current != prev + 1) {
                ranges.add(formatRange(start, prev));
                start = current;
            }
            prev = current;
        }
        ranges.add(formatRange(start, prev));
        return String.join(", ", ranges);
    }

    private static String formatRange(int start, int end) {
        if (start == end) {
            return String.format("%02d:00", start);
        }
        return String.format("%02d:00-%02d:00", start, end + 1);
    }

    public static String explainSolutionFailure(SchedulingSolution solution, SchedulingProblem problem) {
        StringBuilder sb = new StringBuilder();

        sb.append("═══════════════════════════════════════════════════════════════\n");
        sb.append("                  SOLUTION FAILURE ANALYSIS                   \n");
        sb.append("═══════════════════════════════════════════════════════════════\n\n");

        sb.append(String.format("Solver Status: %s\n", solution.getSolverStatus()));
        sb.append(String.format("Feasible: %s\n", solution.isFeasible()));
        sb.append(String.format("Solving Time: %d ms\n\n", solution.getSolvingTimeMs()));

        if (solution.isFeasible()) {
            sb.append("The solver found a valid schedule.\n");
        } else {
            sb.append("The solver could NOT find a valid schedule.\n\n");

            sb.append("POSSIBLE CAUSES:\n");
            sb.append("───────────────────────────────────────────────────────────────\n");

            DiagnosticReport report = analyze(problem);
            if (report.hasIssues()) {
                for (String issue : report.getIssues()) {
                    sb.append("  • ").append(issue).append("\n");
                }
            } else {
                sb.append("  • No obvious issues detected.\n");
                sb.append("  • The problem may be too complex for the time limit.\n");
                sb.append("  • Try increasing the time limit.\n");
            }

            sb.append("\nRECOMMENDATIONS:\n");
            sb.append("───────────────────────────────────────────────────────────────\n");

            int empCount = problem.getEmployees().size();
            int totalDemand = 0;
            for (Role role : problem.getRoles()) {
                for (int hour = 0; hour < 24; hour++) {
                    totalDemand += problem.getDemand(role, hour);
                }
            }

            if (empCount < totalDemand / 8) {
                sb.append("  1. Add more employees to meet demand.\n");
            }
            if (!report.getIssues().isEmpty()) {
                sb.append("  2. Fix the issues listed above before retrying.\n");
            }
            sb.append("  3. Try increasing time limit for complex problems.\n");
            sb.append("  4. Verify all employees have required skills.\n");
        }

        return sb.toString();
    }
}
