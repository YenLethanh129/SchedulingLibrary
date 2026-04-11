# Cấu Trúc Dự Án SchedulingLibrary

## Tổng Quan
SchedulingLibrary là thư viện Java 22 để giải quyết bài toán xếp lịch nhân viên sử dụng Integer Linear Programming (ILP) với Google OR-Tools.

## Cấu Trúc Thư Mục

```
SchedulingLibrary/
├── pom.xml                              # Maven configuration
├── README.md                            # Hướng dẫn chi tiết (tiếng Anh/Việt)
├── QUICKSTART.md                        # Hướng dẫn nhanh bắt đầu
├── GETTING_STARTED.md                   # Hướng dẫn bắt đầu (trùng với QUICKSTART)
├── API_REFERENCE.md                     # Tài liệu API chi tiết
├── PROJECT_STRUCTURE.md                 # Cấu trúc dự án & luồng công việc
├── STRUCTURE.md                         # File này - Tổng quan cấu trúc
├── ALGORITHM_LOGIC.md                   # Logic giải thuật chi tiết
├── output.md                            # Yêu cầu đầu ra
├── logsAi.md                            # Logs hoạt động của AI Assistant
├── sample_input.json                    # Dữ liệu JSON mẫu
└── src/
    ├── main/
    │   ├── java/com/scheduling/
    │   │   ├── model/                   # 📦 Model classes (bộ dữ liệu)
    │   │   │   ├── Role.java            # Vai trò (Cashier, Manager, ...)
    │   │   │   ├── TimeSlot.java        # Khung giờ (6:00-7:00, ...)
    │   │   │   ├── Shift.java           # Ca làm việc (6:00-14:00, 8 giờ)
    │   │   │   ├── Employee.java        # Nhân viên
    │   │   │   ├── SchedulingProblem.java # Định nghĩa bài toán (Sets & Parameters)
    │   │   │   ├── EmployeeSchedule.java  # Lịch làm việc của nhân viên
    │   │   │   └── SchedulingSolution.java # Kết quả giải pháp
    │   │   │
    │   │   ├── solver/                  # 🔧 Optimization solver
    │   │   │   └── SchedulingSolver.java # Giải bài toán ILP
    │   │   │
    │   │   ├── constraint/              # ⚙️ Ràng buộc ILP
    │   │   │   └── ConstraintBuilder.java # Xây dựng 3 ràng buộc chính
    │   │   │
    │   │   └── util/                    # 🛠️ Tiện ích
    │   │       ├── DataLoader.java      # Tải dữ liệu từ JSON
    │   │       ├── DataExporter.java    # Xuất kết quả ra JSON
    │   │       ├── SchedulingExample.java # Ví dụ cơ bản
    │   │       └── AdvancedExample.java # Ví dụ nâng cao
    │   │
    │   └── resources/
    │       └── logback.xml              # Cấu hình logging
    │
    └── test/
        └── java/                        # (Không có test trong phiên bản này)
```

## Mô Tả Chi Tiết Từng Thành Phần

### 📦 Model Classes (`com.scheduling.model`)
Lớp | Mục đích | Trách nhiệm
--- | -------- | -----------
**Role.java** | Đại diện vai trò | Lưu id, name, minDemand
**TimeSlot.java** | Khung giờ đơn lẻ | Kiểm tra giờ hợp lệ (0-23)
**Shift.java** | Ca làm việc | Lưu ca, kiểm tra bao phủ giờ, tính duration (5-8h)
**Employee.java** | Nhân viên | Quản lý kỹ năng, lưu tập hợp vai trò
**SchedulingProblem.java** | Định nghĩa bài toán | Tập hợp E, R, S, T; Demand matrix D[r,t]
**EmployeeSchedule.java** | Lịch cá nhân | Lưu tập phân công (shift + role) cho từng nhân viên
**SchedulingSolution.java** | Kết quả giải | Lưu Map<Emp, Schedule>, status, objective value

### 🔧 Solver & Constraint
Lớp | Mục đích | Trách nhiệm
--- | -------- | -----------
**SchedulingSolver.java** | Công cụ giải ILP | Khởi tạo biến, xây dựng mục tiêu, gọi solver
**ConstraintBuilder.java** | Xây dựng ràng buộc | Tạo 3 ràng buộc: Demand, ShiftLimit, Skill

### 🛠️ Utility Classes
Lớp | Mục đích | Trách nhiệm
--- | -------- | -----------
**DataLoader.java** | Tải dữ liệu | Đọc JSON, tạo bài toán mẫu
**DataExporter.java** | Xuất kết quả | Viết JSON, tạo báo cáo text
**SchedulingExample.java** | Ví dụ cơ bản | main() với bài toán mẫu nhỏ (6 nhân viên)
**AdvancedExample.java** | Ví dụ nâng cao | main() với bài toán lớn (15 nhân viên)

## Luồng Công Vieng (Workflow)

```
1. INPUT
   ↓
   DataLoader.loadFromJson("input.json")
   ↓
   SchedulingProblem created with:
   • Employees (E1, E2, ... with skills)
   • Roles (R1, R2, ...)
   • Shifts (S1, S2, ...)
   • Demand Matrix (D[r,t])
   ↓
2. SOLVER SETUP
   ↓
   SchedulingSolver solver = new SchedulingSolver(problem)
   ↓
   solver.solve()
   ↓
   • Initialize MPSolver (OR-Tools SCIP/CBC)
   • Create binary variables X[e,s,r]
   • Build objective: minimize Σ(C_s * X)
   • Build constraints (Demand, ShiftLimit, Skill)
   • Solve ILP problem
   ↓
   SchedulingSolution returned
   ↓
3. OUTPUT & EXPORT
   ↓
   if (solution.isFeasible()) {
   • Print kết quả
   • Export ra JSON
   • Hiển thị báo cáo
   }
```

## Mô Hình Toán Học (ILP)

### Decision Variables
```
X[e,s,r] ∈ {0, 1}
  e ∈ E: Nhân viên
  s ∈ S: Ca làm việc
  r ∈ R: Vai trò
```

### Objective (Minimize)
```
Z = Σ_e Σ_s Σ_r (C_s * X[e,s,r])
Tối ưu hóa: Tổng giờ làm việc tối thiểu
```

### Constraints

**Constraint 1: Demand** (ConstraintBuilder.buildDemandConstraints)
```
Σ_e Σ_s (X[e,s,r] * W[s,t]) >= D[r,t]
∀r ∈ R, ∀t ∈ T
```

**Constraint 2: ShiftLimit** (ConstraintBuilder.buildShiftLimitConstraints)
```
Σ_s Σ_r X[e,s,r] <= 1
∀e ∈ E
```

**Constraint 3: Skill** (ConstraintBuilder.buildSkillConstraints)
```
X[e,s,r] <= A[e,r]
∀e, s, r
```

### Sets (Tập hợp trong Model)
Ký hiệu | Java Class | Ý nghĩa | Phạm vi
------- | ---------- | ------- | -------
E | `Set<Employee>` | Nhân viên | 1-100
R | `Set<Role>` | Vai trò | 3-10
S | `Set<Shift>` | Ca làm việc | 4-20
T | - | Khung giờ (0-23) | Cố định 24

### Parameters (Tham số trong Model)
Ký hiệu | Java | Ý nghĩa | Kiểu
------- | ---- | ------- | ----
D[r,t] | `Map<Role, Map<Integer, Integer>>` | Nhu cầu | int >= 0
W[s,t] | `boolean` (computed) | Bao phủ | 0/1
A[e,r] | `Employee.hasSkill()` | Kỹ năng | 0/1
C[s] | `Shift.getDuration()` | Độ dài ca | 5-8

## Dependencies Toán Học
```
OR-Tools (Google)
    ↓
MPSolver (SCIP/CBC)
    ↓
ILP Formulation
    ↓
Optimal/Feasible Solution
```

## Cách Sử Dụng

### Build
```bash
mvn clean install
```

### Chạy ví dụ mẫu
```bash
mvn exec:java -Dexec.mainClass="com.scheduling.util.SchedulingExample"
```

### Chạy ví dụ nâng cao
```bash
mvn exec:java -Dexec.mainClass="com.scheduling.util.AdvancedExample"
```

### Tích hợp vào project
```java
import com.scheduling.util.DataLoader;
import com.scheduling.solver.SchedulingSolver;

public class YourProject {
    public static void main(String[] args) throws Exception {
        var problem = DataLoader.loadFromJson("your_data.json");
        var solver = new SchedulingSolver(problem);
        var solution = solver.solve();
        System.out.println(solution);
    }
}
```

## Lưu Ý Quan Trọng
- Ca làm việc phải từ 5-8 tiếng (theo đề bài)
- Mỗi nhân viên tối đa 1 ca/ngày
- Nhân viên chỉ có thể làm vai trò mà họ có kỹ năng
- Solver dùng Google OR-Tools (SCIP/CBC)

--- 
*File STRUCTURE.md được tạo ra để tổng hợp thông tin cấu trúc dự án từ các file nguồn hiện có.*