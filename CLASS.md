# Báo cáo Chức năng và Nhiệm vụ các Class (Trừ Models)

Tài liệu này mô tả chi tiết các class thực hiện logic nghiệp vụ, xử lý dữ liệu và giải quyết bài toán tối ưu trong hệ thống lập lịch nhân viên.

---

## 1. Package `com.scheduling`

### Class `Main`
**Nhiệm vụ:** Điểm bắt đầu của ứng dụng, chịu trách nhiệm điều phối luồng xử lý từ tải dữ liệu, chạy solver đến hiển thị kết quả.

*   **`main(String[] args)`**
    *   **Nhiệm vụ:** Khởi tạo ứng dụng và gọi xử lý cho các test case.
    *   **Input:** `String[] args` (Tham số dòng lệnh).
    *   **Output:** Không có (Void).
*   **`processSchedule(String filename, String title)`**
    *   **Nhiệm vụ:** Thực hiện toàn bộ quy trình cho một file test case cụ thể (Load -> Solve -> Print).
    *   **Input:** `String filename` (Tên file JSON), `String title` (Tiêu đề hiển thị).
    *   **Output:** Không có (Void).
*   **`printScheduleInTableFormat(SchedulingSolution solution, SchedulingProblem problem)`**
    *   **Nhiệm vụ:** In lịch làm việc ra console dưới dạng bảng theo từng vai trò, ngày trong tuần là cột, nhân viên là hàng.
    *   **Input:** `SchedulingSolution solution`, `SchedulingProblem problem`.
    *   **Output:** Không có (Void).
*   **`getShiftTimeRangeForEmployeeOnDay(EmployeeSchedule schedule, int dayIndex)`**
    *   **Nhiệm vụ:** Lấy chuỗi định dạng thời gian (vd: "6-14") của một nhân viên trong một ngày cụ thể.
    *   **Input:** `EmployeeSchedule schedule`, `int dayIndex` (0-6).
    *   **Output:** `String` (Khoảng thời gian hoặc chuỗi rỗng).
*   **`countEmployeesWorkingOnDay(List<Employee> employees, SchedulingSolution solution, int dayIndex)`**
    *   **Nhiệm vụ:** Đếm tổng số nhân viên làm việc trong một ngày cho một vai trò nhất định.
    *   **Input:** `List<Employee> employees`, `SchedulingSolution solution`, `int dayIndex`.
    *   **Output:** `int` (Số lượng nhân viên).

---

## 2. Package `com.scheduling.solver`

### Class `SchedulingSolver`
**Nhiệm vụ:** Sử dụng thư viện Google OR-Tools để giải bài toán Quy hoạch Tuyến tính Nguyên (ILP).

*   **`solve()`**
    *   **Nhiệm vụ:** Thực hiện các bước giải toán: Khởi tạo solver, tạo biến, xây dựng hàm mục tiêu, thêm ràng buộc và gọi lệnh giải.
    *   **Input:** Không có (Sử dụng dữ liệu từ thuộc tính `problem`).
    *   **Output:** `SchedulingSolution` (Chứa kết quả lịch làm việc hoặc thông tin lỗi).
*   **`createVariables(MPSolver solver)`**
    *   **Nhiệm vụ:** Tạo các biến quyết định nhị phân $X_{e,s,r}$ (Nhân viên $e$ làm ca $s$ với vai trò $r$).
    *   **Input:** `MPSolver solver`.
    *   **Output:** `Map<String, Map<String, Map<String, MPVariable>>>` (Cấu trúc lưu trữ biến).
*   **`buildObjectiveFunction(MPSolver solver, ...)`**
    *   **Nhiệm vụ:** Xây dựng hàm mục tiêu tối thiểu hóa tổng số giờ làm việc.
    *   **Input:** `MPSolver solver`, `Map of variables`.
    *   **Output:** Không có (Void).
*   **`buildConstraints(MPSolver solver, ...)`**
    *   **Nhiệm vụ:** Gọi `ConstraintBuilder` để thêm các ràng buộc vào mô hình.
    *   **Input:** `MPSolver solver`, `Map of variables`.
    *   **Output:** Không có (Void).
*   **`buildSolution(MPSolver solver, ...)`**
    *   **Nhiệm vụ:** Trích xuất giá trị từ các biến sau khi giải để tạo đối tượng kết quả.
    *   **Input:** `MPSolver solver`, `Map of variables`, `ResultStatus status`, `long solvingTime`.
    *   **Output:** `SchedulingSolution`.

---

## 3. Package `com.scheduling.constraint`

### Class `ConstraintBuilder`
**Nhiệm vụ:** Xây dựng các ràng buộc toán học cho solver.

*   **`buildDemandConstraints(MPSolver solver, SchedulingProblem problem, ...)`**
    *   **Nhiệm vụ:** Đảm bảo mỗi giờ trong ngày đều có đủ số lượng nhân viên tối thiểu cho từng vai trò theo yêu cầu.
    *   **Input:** `MPSolver solver`, `SchedulingProblem problem`, `variables`.
    *   **Output:** `List<MPConstraint>`.
*   **`buildShiftLimitConstraints(MPSolver solver, SchedulingProblem problem, ...)`**
    *   **Nhiệm vụ:** Đảm bảo mỗi nhân viên chỉ làm tối đa 1 ca mỗi ngày.
    *   **Input:** `MPSolver solver`, `SchedulingProblem problem`, `variables`.
    *   **Output:** `List<MPConstraint>`.
*   **`buildSkillConstraints(MPSolver solver, SchedulingProblem problem, ...)`**
    *   **Nhiệm vụ:** Đảm bảo nhân viên chỉ được phân công vào vai trò mà họ có kỹ năng chuyên môn.
    *   **Input:** `MPSolver solver`, `SchedulingProblem problem`, `variables`.
    *   **Output:** `List<MPConstraint>`.

---

## 4. Package `com.scheduling.util`

### Class `DataLoader`
**Nhiệm vụ:** Đọc dữ liệu từ file JSON và tự động tạo các ca làm việc linh hoạt.

*   **`loadFromJson(String filePath)`**
    *   **Nhiệm vụ:** Parse file JSON thành đối tượng `SchedulingProblem`, xử lý thông tin nhân viên, vai trò, kỹ năng và nhu cầu.
    *   **Input:** `String filePath`.
    *   **Output:** `SchedulingProblem`.
*   **`generateFlexibleShifts(SchedulingProblem problem)`**
    *   **Nhiệm vụ:** Tự động tạo tất cả các tổ hợp ca làm việc khả thi (từ 5-8 tiếng) dựa trên khung giờ sẵn sàng của từng nhân viên.
    *   **Input:** `SchedulingProblem problem`.
    *   **Output:** `Map<String, Shift>`.

### Class `DataExporter`
**Nhiệm vụ:** Xuất kết quả sau khi giải ra các định dạng khác nhau.

*   **`exportToJson(SchedulingSolution solution, String filePath)`**
    *   **Nhiệm vụ:** Lưu kết quả lịch làm việc chi tiết vào file JSON.
    *   **Input:** `SchedulingSolution solution`, `String filePath`.
    *   **Output:** Không có (Void).
*   **`generateReport(SchedulingSolution solution)`**
    *   **Nhiệm vụ:** Tạo báo cáo tổng hợp dưới dạng văn bản (String) để hiển thị trên console.
    *   **Input:** `SchedulingSolution solution`.
    *   **Output:** `String` (Báo cáo chi tiết).

### Class `SchedulingDiagnostics`
**Nhiệm vụ:** Phân tích dữ liệu đầu vào để tìm ra các nguyên nhân khiến bài toán không thể giải được (Infeasible).

*   **`analyze(SchedulingProblem problem)`**
    *   **Nhiệm vụ:** Chạy các hàm kiểm tra lỗi logic và thống kê dữ liệu.
    *   **Input:** `SchedulingProblem problem`.
    *   **Output:** `DiagnosticReport`.
*   **`analyzeSkillGaps(...)`**
    *   **Nhiệm vụ:** Kiểm tra xem có vai trò nào không có nhân viên nào đủ kỹ năng đảm nhận hoặc thiếu nhân viên tại giờ cao điểm.
    *   **Input:** `SchedulingProblem problem`, `issues list`, `statistics map`.
    *   **Output:** Không có (Void).
*   **`analyzeDemandCoverage(...)`**
    *   **Nhiệm vụ:** Kiểm tra xem các ca làm việc có bao phủ hết các khung giờ có nhu cầu hay không.
    *   **Input:** `SchedulingProblem problem`, `issues list`, `statistics map`.
    *   **Output:** Không có (Void).
*   **`analyzeEmployeeCapacity(...)`**
    *   **Nhiệm vụ:** Tính toán xem tổng số nhân viên hiện có có đủ để đáp ứng tổng số giờ làm việc yêu cầu hay không.
    *   **Input:** `SchedulingProblem problem`, `issues list`, `statistics map`.
    *   **Output:** Không có (Void).
*   **`explainSolutionFailure(SchedulingSolution solution, SchedulingProblem problem)`**
    *   **Nhiệm vụ:** Tạo thông điệp giải thích chi tiết nguyên nhân thất bại của solver dựa trên kết quả phân tích.
    *   **Input:** `SchedulingSolution solution`, `SchedulingProblem problem`.
    *   **Output:** `String`.

---
