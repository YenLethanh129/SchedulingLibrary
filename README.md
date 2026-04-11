# Staff Scheduling Library

Thư viện Java 22 để giải quyết bài toán xếp lịch nhân viên sử dụng **Quy hoạch Tuyến tính Nguyên (Integer Linear Programming - ILP)**.

## Tính năng

✅ Giải bài toán xếp lịch với:

- Tối ưu hóa chi phí nhân sự (tổng giờ làm việc)
- Đáp ứng nhu cầu nhân sự tại mỗi khung giờ
- Ràng buộc kỹ năng (nhân viên chỉ làm vai trò mà họ có kỹ năng)
- Giới hạn 1 ca/ngày cho mỗi nhân viên

✅ Hỗ trợ:

- Đầu vào từ file JSON
- Đầu vào lập trình từ code
- Báo cáo chi tiết kết quả

## Yêu cầu

- Java 22 trở lên
- Maven 3.8.1 trở lên

## Cải đặt

```bash
cd SchedulingLibrary
mvn clean install
```

## Sử dụng

### 1. Từ file JSON

```java
import com.scheduling.model.SchedulingProblem;
import com.scheduling.solver.SchedulingSolver;
import com.scheduling.model.SchedulingSolution;
import com.scheduling.util.DataLoader;

// Tải bài toán từ file JSON
SchedulingProblem problem = DataLoader.loadFromJson("path/to/input.json");

// Khởi tạo solver (10 giây timeout)
SchedulingSolver solver = new SchedulingSolver(problem, 10000);

// Giải bài toán
SchedulingSolution solution = solver.solve();

// Kiểm tra kết quả
if (solution.isFeasible()) {
    System.out.println("Total working hours: " + solution.getObjectiveValue());
    solution.getSchedules().forEach((emp, schedule) -> {
        System.out.println(emp.getName() + ": " + schedule.getTotalHours() + " hours");
    });
}
```

### 2. Lập trình từ code

```java
import com.scheduling.model.*;
import com.scheduling.solver.SchedulingSolver;
import com.scheduling.model.SchedulingSolution;

// Tạo bài toán
SchedulingProblem problem = new SchedulingProblem();

// Thêm vai trò
Role cashier = new Role("R1", "Cashier", 2);
problem.addRole(cashier);

// Thêm nhân viên
Employee alice = new Employee("E1", "Alice");
alice.addSkill(cashier);
problem.addEmployee(alice);

// Thêm ca làm việc (5-8 tiếng)
Shift shift = new Shift("S1", 6, 8);  // 6h-14h (8 tiếng)
problem.addShift(shift);

// Thiết lập nhu cầu
for (int hour = 6; hour < 14; hour++) {
    problem.setDemand(cashier, hour, 2);
}

// Giải bài toán
SchedulingSolver solver = new SchedulingSolver(problem);
SchedulingSolution solution = solver.solve();

// Sử dụng kết quả
System.out.println(solution);
```

### 3. Sử dụng bài toán mẫu

```java
import com.scheduling.util.DataLoader;
import com.scheduling.util.SchedulingExample;

// Tạo bài toán mẫu cho cửa hàng Fastfood
SchedulingProblem problem = DataLoader.createSampleProblem();

// Giải và in kết quả
SchedulingSolver solver = new SchedulingSolver(problem);
SchedulingSolution solution = solver.solve();
SchedulingExample.printSolution(solution);
```

## Định dạng JSON Input

```json
{
  "employees": [
    {
      "id": "E1",
      "name": "Alice",
      "skills": ["R1", "R2"]
    }
  ],
  "roles": [
    {
      "id": "R1",
      "name": "Cashier",
      "minDemand": 2
    }
  ],
  "shifts": [
    {
      "id": "S1",
      "startHour": 6,
      "duration": 8
    }
  ],
  "demand": {
    "R1": {
      "6": 2,
      "7": 2,
      "8": 2,
      ...
    }
  }
}
```

## Mô hình Toán học

### Hàm mục tiêu (Objective Function)

**Minimize:** $Z = \sum_{e \in E} \sum_{s \in S} \sum_{r \in R} (C_s \cdot X_{e,s,r})$

Tối ưu hóa tổng số giờ làm việc của tất cả nhân viên.

### Ràng buộc (Constraints)

**Ràng buộc 1: Đáp ứng nhu cầu nhân sự**
$$\sum_{e \in E} \sum_{s \in S} (X_{e,s,r} \cdot W_{s,t}) \geq D_{r,t} \quad \forall r \in R, \forall t \in T$$

**Ràng buộc 2: Giới hạn ca làm việc**
$$\sum_{s \in S} \sum_{r \in R} X_{e,s,r} \leq 1 \quad \forall e \in E$$

**Ràng buộc 3: Ràng buộc kỹ năng**
$$X_{e,s,r} \leq A_{e,r} \quad \forall e \in E, \forall s \in S, \forall r \in R$$

**Ràng buộc 4: Nhị phân**
$$X_{e,s,r} \in \{0, 1\}$$

## Cơ cấu thư viện

```
SchedulingLibrary/
├── src/main/java/com/scheduling/
│   ├── model/
│   │   ├── Employee.java          # Nhân viên
│   │   ├── Role.java              # Vai trò
│   │   ├── Shift.java             # Ca làm việc
│   │   ├── schedulingProblem.java # Bài toán
│   │   ├── EmployeeSchedule.java  # Lịch nhân viên
│   │   └── SchedulingSolution.java # Kết quả
│   ├── solver/
│   │   └── SchedulingSolver.java   # Solver chính
│   ├── constraint/
│   │   └── ConstraintBuilder.java  # Xây dựng ràng buộc
│   └── util/
│       ├── DataLoader.java         # Tải dữ liệu
│       └── SchedulingExample.java  # Ví dụ
├── pom.xml
├── sample_input.json
└── README.md
```

## Dependencies

- **OR-Tools**: Thư viện tối ưu hóa từ Google
- **Jackson**: Thư viện JSON
- **SLF4J + Logback**: Logging

## Chạy ví dụ

```bash
cd SchedulingLibrary

# Chạy ví dụ mẫu
mvn exec:java -Dexec.mainClass="com.scheduling.util.SchedulingExample"

# Hoặc: Chạy từ IDE (F5 trong VS Code)
```

## Mở rộng thư viện

Để thêm các ràng buộc khác, chỉnh sửa `ConstraintBuilder.java`:

```java
// Ví dụ: Thêm ràng buộc về giờ nghỉ tối thiểu
public static List<MPConstraint> buildRestConstraints(...) {
    // ...
}
```

## Lưu ý

- Ca làm việc phải từ 5-8 tiếng (theo đề bài)
- Mỗi nhân viên tối đa 1 ca/ngày
- Nhân viên chỉ có thể làm vai trò mà họ có kỹ năng
- Solver dùng Google OR-Tools (SCIP/CBC)

## Liên hệ

Để báo cáo lỗi hoặc yêu cầu tính năng, vui lòng tạo issue.
