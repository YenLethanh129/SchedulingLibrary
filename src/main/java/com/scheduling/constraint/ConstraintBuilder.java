package com.scheduling.constraint;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.ortools.Loader;
import com.google.ortools.linearsolver.MPConstraint;
import com.google.ortools.linearsolver.MPSolver;
import com.google.ortools.linearsolver.MPVariable;
import com.scheduling.model.Employee;
import com.scheduling.model.Role;
import com.scheduling.model.SchedulingProblem;
import com.scheduling.model.Shift;

/**
 * Xây dựng các ràng buộc cho bài toán xếp lịch ILP.
 * Theo mô hình toán học:
 * - Ràng buộc 1: Đáp ứng nhu cầu nhân sự
 * - Ràng buộc 2: Mỗi nhân viên tối đa 1 ca/ngày
 * - Ràng buộc 3: Ràng buộc kỹ năng
 */
public class ConstraintBuilder {

    static {
        Loader.loadNativeLibraries();
    }

    /**
     * Ràng buộc 1: Đáp ứng yêu cầu nhu cầu nhân sự theo từng ngày.
     * Tại bất kỳ ngày d và giờ t, tổng số nhân viên đang làm vai trò r phải >= D[r,t]
     * Σ_e Σ_s (X[e,s,r] * W[s,t,d]) >= D[r,t]  ∀r ∈ R, ∀d ∈ [0..6], ∀t ∈ T
     */
    /**
     * Ràng buộc 1: Đáp ứng yêu cầu nhu cầu nhân sự theo từng ngày.
     * Tại bất kỳ ngày d và giờ t, tổng số nhân viên đang làm vai trò r phải >= D[r,t]
     */
    public static List<MPConstraint> buildDemandConstraints(
            MPSolver solver,
            SchedulingProblem problem,
            Map<String, Map<String, Map<String, MPVariable>>> variables) {

        List<MPConstraint> constraints = new ArrayList<>();

        Set<Role> roles = problem.getRoles();
        Set<Employee> employees = problem.getEmployees();
        Set<Shift> shifts = problem.getShifts();

        // Với mỗi vai trò r
        for (Role role : roles) {
            // Với mỗi ngày trong tuần d
            for (int day = 0; day < 7; day++) {
                // Với mỗi ca s trong ngày đó
                for (Shift shift : shifts) {
                    // Chỉ xét shift thuộc đúng ngày đang xét
                    if (shift.getDayOfWeek() != day) {
                        continue;
                    }

                    // Lấy demand theo ngày và ca (dùng day + startHour của shift làm key)
                    int demand = problem.getDemand(role, day, shift.getStartHour());
                    if (demand <= 0) {
                        continue;
                    }

                    double[] coefficients = new double[employees.size()];
                    MPVariable[] vars = new MPVariable[employees.size()];
                    int idx = 0;

                    // Tính tổng: Σ_e (X[e,shift,r]) >= demand[shift]
                    for (Employee emp : employees) {
                        String empId = emp.getId();
                        String shiftId = shift.getId();
                        String roleId = role.getId();

                        if (variables.containsKey(empId) &&
                                variables.get(empId).containsKey(shiftId) &&
                                variables.get(empId).get(shiftId).containsKey(roleId)) {

                            // W[shift] = 1 nếu ca tồn tại (đã được kiểm tra availability khi tạo biến)
                            vars[idx] = variables.get(empId).get(shiftId).get(roleId);
                            coefficients[idx] = 1.0;
                            idx++;
                        }
                    }

                    // Tạo ràng buộc: Σ >= demand của ca đó
                    if (idx > 0) {
                        MPConstraint constraint = solver.makeConstraint(
                                demand, Double.POSITIVE_INFINITY,
                                String.format("demand_%s_%s", role.getId(), shift.getId())
                        );
                        for (int i = 0; i < idx; i++) {
                            constraint.setCoefficient(vars[i], coefficients[i]);
                        }
                        constraints.add(constraint);
                    }
                }
            }
        }

        return constraints;
    }

    /**
     * Ràng buộc 2: Mỗi nhân viên chỉ được làm tối đa 1 ca/ngày.
     * Σ_s Σ_r X[e,s,r] <= 1  ∀e ∈ E, ∀day ∈ {0..6}
     * (Chỉ tính các shifts trong cùng một ngày)
     */
    public static List<MPConstraint> buildShiftLimitConstraints(
            MPSolver solver,
            SchedulingProblem problem,
            Map<String, Map<String, Map<String, MPVariable>>> variables) {

        List<MPConstraint> constraints = new ArrayList<>();

        Set<Employee> employees = problem.getEmployees();
        Set<Shift> shifts = problem.getShifts();
        Set<Role> roles = problem.getRoles();

        // Với mỗi nhân viên e và mỗi ngày trong tuần
        for (Employee emp : employees) {
            String empId = emp.getId();
            
            // Tạo ràng buộc cho mỗi ngày trong tuần (0-6)
            for (int day = 0; day < 7; day++) {
                List<MPVariable> dayVars = new ArrayList<>();
                
                // Tính tổng: Σ_s Σ_r X[e,s,r] cho các shifts trong ngày này
                for (Shift shift : shifts) {
                    // Chỉ xét các shifts thuộc ngày này hoặc áp dụng cho tất cả các ngày
                    if (shift.getDayOfWeek() == day || shift.getDayOfWeek() == -1) {
                        for (Role role : roles) {
                            if (variables.containsKey(empId) &&
                                    variables.get(empId).containsKey(shift.getId()) &&
                                    variables.get(empId).get(shift.getId()).containsKey(role.getId())) {

                                dayVars.add(variables.get(empId).get(shift.getId()).get(role.getId()));
                            }
                        }
                    }
                }
                
                // Chỉ tạo ràng buộc nếu có ít nhất 1 biến cho ngày này
                if (!dayVars.isEmpty()) {
                    // Tạo ràng buộc: Σ <= 1
                    MPConstraint constraint = solver.makeConstraint(
                            0, 1,
                            String.format("shift_limit_%s_day%d", empId, day)
                    );
                    for (MPVariable var : dayVars) {
                        constraint.setCoefficient(var, 1.0);
                    }
                    constraints.add(constraint);
                }
            }
        }

        return constraints;
    }

    /**
     * Ràng buộc 3: Ràng buộc kỹ năng.
     * X[e,s,r] <= A[e,r]  ∀e ∈ E, ∀s ∈ S, ∀r ∈ R
     * (Nhân viên chỉ có thể làm vai trò mà họ có kỹ năng)
     */
    public static List<MPConstraint> buildSkillConstraints(
            MPSolver solver,
            SchedulingProblem problem,
            Map<String, Map<String, Map<String, MPVariable>>> variables) {

        List<MPConstraint> constraints = new ArrayList<>();

        Set<Employee> employees = problem.getEmployees();
        Set<Shift> shifts = problem.getShifts();
        Set<Role> roles = problem.getRoles();

        // Với mỗi (e, s, r)
        for (Employee emp : employees) {
            for (Shift shift : shifts) {
                for (Role role : roles) {
                    String empId = emp.getId();

                    // Nếu nhân viên KHÔNG có kỹ năng làm vai trò này
                    if (!emp.hasSkill(role)) {
                        // X[e,s,r] = 0
                        if (variables.containsKey(empId) &&
                                variables.get(empId).containsKey(shift.getId()) &&
                                variables.get(empId).get(shift.getId()).containsKey(role.getId())) {

                            MPVariable var = variables.get(empId).get(shift.getId()).get(role.getId());
                            MPConstraint constraint = solver.makeConstraint(
                                    0, 0,
                                    String.format("skill_%s_%s_%s", empId, shift.getId(), role.getId())
                            );
                            constraint.setCoefficient(var, 1.0);
                            constraints.add(constraint);
                        }
                    }
                }
            }
        }

        return constraints;
    }
}
