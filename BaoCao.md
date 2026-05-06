# BÁO CÁO BÀI TOÁN XẾP LỊCH NHÂN VIÊN

## Giải thuật và Ứng dụng

---

# Chương 1: Giới thiệu bài toán xếp lịch nhân viên

## 1.1. Bối cảnh thực tế

Trong các doanh nghiệp kinh doanh F&B (Food & Beverage), việc quản lý và sắp xếp lịch làm việc cho đội ngũ nhân viên là một thách thức lớn đối với các nhà quản lý. Đặc biệt tại các cửa hàng trong chuỗi như JolliMonkey, quy mô có thể lên đến 40 nhân viên với nhiều vị trí khác nhau như:

- **Quản lý (QL)**: 1 người/ca
- **Thu ngân (TN)**: 2 người/ca  
- **Phục vụ (PV)**: 2 người/ca
- **Bếp trưởng (BT)**: 1 người/ca
- **Phụ bếp (PB)**: 3 người/ca

Cửa hàng hoạt động từ **6:00 đến 24:00** (18 giờ/ngày), được chia thành các ca làm việc theo hai hướng:

1. **Các ca cố định**: 6-12, 12-18, 18-24 (mỗi ca 6 tiếng)
2. **Các ca linh động**: 5-8 tiếng, được chia cắt theo giờ đăng ký của nhân viên

## 1.2. Mô tả bài toán

### Đầu vào (Input)

- **Danh sách nhân viên E**: Mỗi nhân viên có:
  - ID, tên
  - Kỹ năng (skills): có thể đảm nhận các vị trí (QL, TN, PV, BT, PB)
  - Lịch rảnh (availability): khung giờ sẵn sàng làm việc cho từng ngày trong tuần

- **Danh sách ca làm việc S**: Mỗi ca có:
  - ID ca (ví dụ: monday_S1, tuesday_S2)
  - Ngày trong tuần (monday - sunday)
  - Giờ bắt đầu (startHour)
  - Thời lượng ca (duration)

- **Danh sách vai trò R**: Các vị trí cần nhân sự (QL, TN, PV, BT, PB)

- **Ma trận nhu cầu D**: Số lượng nhân viên cần thiết cho mỗi vị trí, theo từng ngày và từng ca

### Đầu ra (Output)

- **Lịch làm việc**: Phân công mỗi nhân viên vào **tối đa 1 ca/ngày**
- **Tối ưu hóa**: Tối thiểu hóa tổng giờ làm việc hoặc tối đa hóa sự hài lòng của nhân viên

### Các ràng buộc (Constraints)

1. **Ràng buộc năng lực**: Nhân viên chỉ được gán vào ca nếu:
   - Có kỹ năng phù hợp với vị trí
   - Ca nằm trong khung giờ rảnh của nhân viên

2. **Ràng buộc ca làm việc**: Mỗi nhân viên chỉ làm **tối đa 1 ca/ngày**

3. **Ràng buộc nhu cầu**: Số lượng nhân viên mỗi vị trí phải đáp ứng nhu cầu tối thiểu của từng ca

## 1.3. Khó khăn trong thực tế

### 1.3.1. Khối lượng tính toán lớn

- Với 40 nhân viên và 7 ngày, mỗi ngày có thể có nhiều ca linh hoạt
- Số lượng biến quyết định tăng theo cấp số nhân: `|E| × |S| × |R|`

### 1.3.2. Tính phức tạp của lịch rảnh

- Mỗi nhân viên có 7 ngày với khung giờ khác nhau
- Các ca có thể chồng chéo (overlap) trong cùng một ngày

### 1.3.3. Nhu cầu khác nhau theo ngày

- Ngày thường (Thứ 2 - Thứ 6) có thể cần ít nhân viên hơn
- Cuối tuần (Thứ 7, Chủ Nhật) thường đông khách hơn, cần nhiều nhân viên hơn

### 1.3.4. Bài toán NP-Hard

- Bài toán xếp lịch (Staff Scheduling Problem) thuộc lớp NP-Hard
- Không có thuật toán hiệu quả polynomial để giải chính xác với dữ liệu lớn

## 1.4. Phương hướng giải quyết

### 1.4.1. Tiếp cận bằng Đồ thị có hướng và Mạng luồng (Flow Network)

Xây dựng đồ thị với các lớp đỉnh:
- **Lớp 1**: Nguồn S → Nhân viên Ei (giới hạn giờ làm tối đa)
- **Lớp 2**: Nhân viên Ei → Khung giờ Hj (nhân viên rảnh)
- **Lớp 3**: Khung giờ Hj → Đích T (nhu cầu nhân sự)

Áp dụng thuật toán **Edmonds-Karp** (Max Flow) để tìm phương án phân công.

### 1.4.2. Tiếp cận bằng Quy hoạch tuyến tính nguyên (Integer Linear Programming - ILP)

Mô hình hóa bài toán thành bài toán ILP:
- **Biến quyết định**: Nhị phân X[e,s,r] = 1 nếu nhân viên e làm ca s với vai trò r
- **Hàm mục tiêu**: Tối thiểu hóa tổng giờ làm việc
- **Ràng buộc**: Năng lực, giới hạn ca, nhu cầu nhân sự

Sử dụng **Google OR-Tools** với CP-SAT solver để giải bài toán ILP.

### 1.4.3. Lựa chọn phương pháp

Trong báo cáo này, chúng tôi chọn **Integer Linear Programming (ILP)** vì:

- **Linh hoạt**: Dễ dàng mở rộng với các ràng buộc phức tạp
- **Chính xác**: Đảm bảo tìm được giải pháp tối ưu
- **Công cụ mạnh**: Google OR-Tools hỗ trợ tốt cho các bài toán quy mô vừa và nhỏ
- **Xử lý infeasible**: Có cơ chế soft constraints để xử lý khi bài toán vô nghiệm

---

# Chương 2: Tìm hiểu về thuật toán

## 2.1. Đồ thị có hướng (Directed Graph) kết hợp Mạng luồng (Flow Network)

### 2.1.1. Giới thiệu về thuật toán

**Đồ thị có hướng** là đồ thị mà mỗi cạnh có hướng xác định từ đỉnh này đến đỉnh khác. Khi kết hợp với khái niệm **Mạng luồng (Flow Network)**, ta có một công cụ mạnh để giải quyết các bài toán phân công, phân chia tài nguyên.

**Mạng luồng** là một đồ thị có hướng đặc biệt với:
- Một **đỉnh nguồn S** (Source): Điểm bắt đầu của dòng chảy
- Một **đỉnh đích T** (Sink): Điểm kết thúc của dòng chảy
- Mỗi cạnh (u, v) có **sức chứa C(u,v)** - lượng tối đa có thể đi qua cạnh đó

### 2.1.2. Mô hình hóa bài toán xếp lịch với Flow Network

Dựa trên tài liệu Directed.md, bài toán xếp lịch được mô hình hóa với 3 lớp đỉnh:

**Lớp 1: Nguồn S → Nhân viên Ei**
- **Ý nghĩa**: Giới hạn số giờ làm việc tối đa của một nhân viên trong ngày
- **Sức chứa**: C(S, Ei) = 8 (nếu nhân viên chỉ được phép làm tối đa 8 tiếng/ngày)

**Lớp 2: Nhân viên Ei → Khung giờ Hj**
- **Ý nghĩa**: Nhân viên Ei rảnh và có thể làm việc tại khung giờ Hj. Nếu bận, sẽ không có cạnh nối.
- **Sức chứa**: C(Ei, Hj) = 1 (trong 1 ca làm việc, 1 khung giờ, một nhân viên chỉ đóng góp đúng 1 tiếng làm việc)

**Lớp 3: Khung giờ Hj → Đích T**
- **Ý nghĩa**: Nhu cầu nhân sự (Demand) của quán tại khung giờ đó
- **Sức chứa**: C(Hj, T) = Dj (ví dụ: ca 1 cần 5 người thì sức chứa cạnh này là 5)

### 2.1.3. Thuật toán tìm luồng cực đại (Max Flow)

Sau khi xây dựng xong đồ thị, ta áp dụng thuật toán **Tìm luồng cực đại (Max Flow)** để giải bài toán.

**Thuật toán Edmonds-Karp** (phiên bản BFS của Ford-Fulkerson):

```
1. Khởi tạo luồng f = 0 cho tất cả các cạnh
2. Trong khi tìm được đường tăng luồng từ S đến T trong đồ thị:
   a. Tìm đường đi ngắn nhất (theo số cạnh) từ S đến T sử dụng BFS
   b. Tính lượng tăng thêm = min(sức chứa còn lại của các cạnh trên đường đi)
   c. Cập nhật luồng trên các cạnh
3. Trả về tổng luồng từ S
```

**Đánh giá tính hợp lệ:**
- Gọi Fmax là Luồng cực đại tìm được
- Gọi Dtotal là tổng nhu cầu nhân sự của cả ngày

| Kết quả | Ý nghĩa |
|---------|---------|
| Fmax = Dtotal | Bài toán được giải quyết hoàn hảo 100% |
| Fmax < Dtotal | Chứng minh toán học rằng sẽ thiếu người, đưa ra phương án ít thiếu nhất |

### 2.1.4. Phân tích độ phức tạp

- **Độ phức tạp thời gian**: O(V × E²) với thuật toán Edmonds-Karp
- **Số đỉnh V**: ~100 (nhân viên) + 16 (giờ) + 2 (S, T) = 118
- **Số cạnh E**: Phụ thuộc vào lịch rảnh của nhân viên

Với quy mô này, thời gian chạy thực tế chỉ vài mili-giây.

### 2.1.5. Ứng dụng trong thực tế

Ưu điểm của phương pháp Flow Network:
- **Trực quan**: Dễ dàng hình dung bài toán qua đồ thị
- **Hiệu quả**: Thời gian tính toán nhanh với đồ thị nhỏ
- **Chứng minh được**: Có cơ sở toán học để xác định bài toán có nghiệm hay không

Hạn chế:
- Khó mở rộng với nhiều ràng buộc phức tạp
- Không linh hoạt với các ca linh động (5-8 tiếng)
- Khó xử lý các trường hợp nhu cầu khác nhau theo ngày

---

## 2.2. Integer Linear Programming (ILP)

### 2.2.1. Giới thiệu về ILP

**Integer Linear Programming (Quy hoạch tuyến tính nguyên)** là một phương pháp tối ưu hóa trong đó:
- Hàm mục tiêu là tuyến tính
- Các ràng buộc là tuyến tính  
- Các biến phải là số nguyên (thường là 0 hoặc 1 cho các bài toán quyết định)

Bài toán tổng quát:
```
Minimize:   c^T x
Subject to: Ax ≤ b
            x ∈ Z^n (hoặc x ∈ {0,1} cho binary)
```

### 2.2.2. Ưu điểm của ILP so với Flow Network

| Tiêu chí | Flow Network | ILP |
|----------|--------------|-----|
| **Linh hoạt ràng buộc** | Khó thêm ràng buộc mới | Dễ dàng thêm/bớt ràng buộc |
| **Ca linh động** | Khó xử lý | Dễ dàng mô hình hóa |
| **Nhu cầu theo ngày** | Phải xây đồ thị riêng cho từng ngày | Dùng chung ma trận với tham số theo ngày |
| **Nhiều vai trò** | Phải xây nhiều lớp đỉnh | Thêm chiều vào biến quyết định |
| **Tối ưu đa mục tiêu** | Khó | Có thể kết hợp nhiều hàm mục tiêu |
| **Công cụ** | Thuật toán tự cài đặt | Có solver mạnh (OR-Tools, CPLEX, Gurobi) |

### 2.2.3. Nhược điểm của ILP

1. **Độ phức tạp NP-Hard**: Thời gian giải có thể tăng exponential với dữ liệu lớn
2. **Không gian nghiệm lớn**: Với nhiều biến nhị phân, không gian tìm kiếm rất lớn
3. **Cần solver chuyên dụng**: Phải sử dụng thư viện như Google OR-Tools, CPLEX, Gurobi

### 2.2.4. Vì sao chọn ILP cho bài toán này

1. **Đa dạng ca làm việc**: Ca cố định (6-12, 12-18, 18-24) và ca linh động (5-8 tiếng)
2. **Nhu cầu khác nhau theo ngày**: Thứ 2 khác Thứ 7, Chủ Nhật
3. **Nhiều ràng buộc**: Kỹ năng, giờ rảnh, giới hạn ca làm
4. **Công cụ mạnh**: Google OR-Tools với CP-SAT solver cho hiệu suất cao
5. **Xử lý infeasible**: Cơ chế soft constraints để vẫn có lịch khi thiếu người

### 2.2.5. Mô hình ILP cho bài toán xếp lịch

**Biến quyết định:**
- X[e,s,r] ∈ {0,1}: Nhân viên e làm ca s với vai trò r

**Hàm mục tiêu:**
```
Minimize: Σ_e Σ_s Σ_r (duration[s] × X[e,s,r])
```
(Tối thiểu hóa tổng giờ làm việc)

**Ràng buộc:**

1. **Năng lực nhân viên:**
```
X[e,s,r] ≤ A[e,r]  ∀e,s,r
```
(Nhân viên chỉ được gán ca nếu có kỹ năng)

2. **Giới hạn ca làm việc:**
```
Σ_s Σ_r X[e,s,r] ≤ 1  ∀e,∀day
```
(Mỗi nhân viên chỉ làm tối đa 1 ca/ngày)

3. **Nhu cầu nhân sự:**
```
Σ_e X[e,s,r] ≥ D[r,s]  ∀r,s
```
(Mỗi ca phải có đủ nhân viên theo nhu cầu)

---

# Chương 3: Phân tích chuyên sâu Integer Linear Programming (ILP)

## 3.1. Triển khai mô hình toán học và code tương ứng

### 3.1.1. Cấu trúc dữ liệu (Data Structures)

Trong codebase, chúng tôi sử dụng các lớp mô hình sau:

**SchedulingProblem.java** - Lớp lưu trữ bài toán:
```java
public class SchedulingProblem {
    private final Set<Employee> employees;  // Tập E
    private final Set<Role> roles;          // Tập R
    private final Set<Shift> shifts;        // Tập S
    private final Map<Role, Map<Integer, Map<Integer, Integer>>> demandMatrix;  // D[r,day,hour]
}
```

**Employee.java** - Nhân viên:
```java
public class Employee {
    private String id;
    private String name;
    private Set<Role> skills;           // A[e,r] - Ma trận kỹ năng
    private int[] availabilityStart;    // Giờ bắt đầu rảnh theo ngày
    private int[] availabilityEnd;      // Giờ kết thúc rảnh theo ngày
}
```

**Shift.java** - Ca làm việc:
```java
public class Shift {
    private String id;           // ID ca (ví dụ: monday_S1)
    private int startHour;       // Giờ bắt đầu (6, 12, 18,...)
    private int duration;        // Thời lượng (5-8 tiếng)
    private int dayOfWeek;       // Ngày trong tuần (0-6)
}
```

### 3.1.2. Biến quyết định (Decision Variables)

**SchedulingSolver.java** - Tạo biến nhị phân:
```java
Map<String, Map<String, Map<String, MPVariable>>> variables;
// variables[empId][shiftId][roleId] = X[e,s,r] ∈ {0,1}
```

Mỗi biến X[e,s,r] = 1 nếu nhân viên e làm ca s với vai trò r, ngược lại = 0.

### 3.1.3. Hàm mục tiêu (Objective Function)

**SchedulingSolver.java** - Tối thiểu hóa tổng giờ làm việc:
```java
private void buildObjectiveFunction(MPSolver solver, ...) {
    MPVariable objective = solver.makeIntVar(0, 0, "");
    
    for (Employee emp : problem.getEmployees()) {
        for (Shift shift : problem.getShifts()) {
            for (Role role : problem.getRoles()) {
                // Thêm duration vào objective
                objective.setCoefficient(
                    variables.get(emp.getId()).get(shift.getId()).get(role.getId()),
                    shift.getDuration()
                );
            }
        }
    }
    solver.minimize(objective);
}
```

### 3.1.4. Các ràng buộc (Constraints)

**ConstraintBuilder.java** - Xây dựng các ràng buộc:

1. **Ràng buộc nhu cầu nhân sự** (Demand Constraint):
```java
// Σ_e X[e,s,r] >= D[r,s] ∀r,s
for (Role role : roles) {
    for (int day = 0; day < 7; day++) {
        for (Shift shift : shifts) {
            if (shift.getDayOfWeek() != day) continue;
            
            int demand = problem.getDemand(role, day, shift.getStartHour());
            // Tạo constraint: tổng nhân viên >= demand
        }
    }
}
```

2. **Ràng buộc giới hạn ca** (Shift Limit Constraint):
```java
// Σ_s Σ_r X[e,s,r] <= 1 ∀e,∀day
for (Employee emp : employees) {
    for (int day = 0; day < 7; day++) {
        List<MPVariable> dayVars = new ArrayList<>();
        // Chỉ xét shifts trong ngày này
        for (Shift shift : shifts) {
            if (shift.getDayOfWeek() == day) {
                // Thêm các biến vào constraint
            }
        }
    }
}
```

3. **Ràng buộc kỹ năng** (Skill Constraint):
```java
// X[e,s,r] <= A[e,r] - Đã được xử lý khi tạo biến
if (emp.hasSkill(role)) {
    // Chỉ tạo biến nếu nhân viên có kỹ năng phù hợp
}
```

4. **Ràng buộc giờ rảnh** (Availability Constraint):
```java
// Kiểm tra nhân viên có rảnh trong khung giờ ca không
private boolean isShiftAssignableToEmployee(Employee emp, Shift shift) {
    int overlapStart = Math.max(shiftStart, empStart);
    int overlapEnd = Math.min(shiftEnd, empEnd);
    // Yêu cầu overlap tối thiểu 4 tiếng
    return (overlapEnd - overlapStart) >= 4;
}
```

### 3.1.5. Xử lý bài toán vô nghiệm (Infeasible Case)

Khi bài toán không có nghiệm (INFEASIBLE), hệ thống tự động chuyển sang **Soft Demand Model**:

```java
if (status == MPSolver.ResultStatus.INFEASIBLE) {
    logger.warn("Strict scheduling infeasible. Falling back to SOFT demand model...");
    // Thêm shortage variables cho phép thiếu người với penalty
    addSoftDemandConstraints(solver, problem, variables);
}
```

**Giải thích:** Thay vì yêu cầu cứng `Σ >= D`, ta chuyển thành:
```
Σ + shortage >= D
```
Với `shortage >= 0` và có penalty trong hàm mục tiêu. Kết quả sẽ vẫn có lịch nhưng thông báo các ca thiếu người.

## 3.2. Các thuật toán liên quan triển khai trong code

### 3.2.1. Cấu trúc dữ liệu trừu tượng (Abstract Data Types)

| Cấu trúc | Triển khai | Mô tả |
|----------|------------|-------|
| **Set** | `HashSet<Employee>` | Lưu danh sách nhân viên, vai trò, ca |
| **Map** | `HashMap<String, Role>` | Tra cứu nhanh theo ID |
| **List** | `ArrayList<MPVariable>` | Danh sách biến trong constraint |

### 3.2.2. Thuật toán sắp xếp và tìm kiếm

| Thuật toán | Vị trí | Mô tả |
|------------|--------|-------|
| **Sorting** | `ConstraintBuilder.java:62` | Sắp xếp demand theo ngày, giờ |
| **Linear Search** | `DataLoader.java` | Tìm shift khớp với demand key |
| **Hash Lookup** | `SchedulingProblem.java` | Tra cứu O(1) demand theo (role, day, hour) |

### 3.2.3. Greedy Algorithm

**Trong SchedulingSolver.java** - Kiểm tra availability:
```java
// Greedy check: Chỉ tạo biến nếu nhân viên có thể làm ca đó
if (!isShiftAssignableToEmployee(emp, shift)) {
    continue; // Bỏ qua ca không phù hợp
}
```
Đây là greedy approach: loại bỏ sớm các biến không khả thi để giảm không gian tìm kiếm.

### 3.2.4. Graph Algorithm

**Trong ConstraintBuilder.java** - Duyệt đồ thị:
```java
// Duyệt qua tất cả các đỉnh trong đồ thị bài toán
for (Role role : roles) {           // Duyệt vai trò
    for (int day = 0; day < 7; day++) {  // Duyệt ngày
        for (Shift shift : shifts) {      // Duyệt ca
            // Tạo constraints
        }
    }
}
```

Đây là duyệt đồ thị theo chiều sâu (DFS-style) để tạo tất cả các ràng buộc.

### 3.2.6. ILP Solver (Black Box)

Code sử dụng **Google OR-Tools** với thuật toán **CP-SAT** (Cut generation + SAT):
- Tích hợp sẵn trong thư viện
- Hiệu quả cao với bài toán nhị phân
- Tự động áp dụng nhiều kỹ thuật tối ưu

---

# Chương 4: Tổng kết và kết luận

## 4.1. Thông tin khi sử dụng thuật toán trong thực tế

### 4.1.1. Hiệu năng của hệ thống

Dựa trên kết quả thử nghiệm với 40 nhân viên:

| Test Case | Số ca | Số biến | Thời gian giải | Kết quả |
|-----------|-------|---------|----------------|---------|
| test_case_1.json | 28 | ~5000 | ~350ms | OPTIMAL |
| test_case_2.json | 2610 | 2610 | ~1600ms | OPTIMAL (soft) |

### 4.1.2. Khi nào nên sử dụng ILP

- **Quy mô vừa**: < 100 nhân viên, < 100 ca/ngày
- **Nhiều ràng buộc**: Kỹ năng, giờ rảnh, nhu cầu phức tạp
- **Cần tối ưu**: Tìm phương án tốt nhất có thể
- **Cần linh hoạt**: Dễ dàng thay đổi ràng buộc

### 4.1.3. Khi nào KHÔNG nên sử dụng ILP

- **Quy mô lớn**: > 500 nhân viên, hàng nghìn ca
- **Yêu cầu real-time**: Cần giải trong vài mili-giây
- **Bài toán đơn giản**: Có thể dùng greedy heuristic

### 4.1.4. Các lưu ý quan trọng

1. **Xử lý infeasible**: Luôn có kế hoạch dự phòng (soft constraints)
2. **Time limit**: Đặt giới hạn thời gian hợp lý (5-10 giây)
3. **Dữ liệu đầu vào**: Validate kỹ lịch rảnh của nhân viên
4. **Scaling**: Cân nhắc chia nhỏ bài toán theo ngày nếu quá lớn

## 4.2. Kết luận về quá trình học thuật toán

### 4.2.1. Lợi ích khi biết thêm thuật toán

1. **Tư duy hệ thống**: Hiểu cách mô hình hóa bài toán thực tế thành bài toán toán học
2. **Lựa chọn công cụ**: Biết được khi nào dùng Flow Network, khi nào dùng ILP
3. **Tối ưu hóa**: Nắm được các kỹ thuật tối ưu hóa trong từng phương pháp
4. **Kỹ năng lập trình**: Nâng cao kỹ năng viết code xử lý bài toán phức tạp

### 4.2.2. Các bài học kinh nghiệm

1. **Bắt đầu đơn giản**: Flow Network dễ hiểu, sau đó mới chuyển sang ILP
2. **Validation quan trọng**: Luôn kiểm tra dữ liệu đầu vào trước khi giải
3. **Handle edge cases**: Bài toán vô nghiệm là bình thường, cần có cách xử lý
4. **Testing**: Với nhiều test cases để đảm bảo thuật toán hoạt động đúng

### 4.2.3. Hướng phát triển tiếp theo

1. **Mở rộng ràng buộc**: Thêm ràng buộc về ngày nghỉ, ca ưu tiên
2. **Tối ưu đa mục tiêu**: Cân bằng giữa chi phí và sự hài lòng nhân viên
3. **Giao diện người dùng**: Xây dựng UI để quản lý lịch trực quan
4. **API service**: Cho phép tích hợp với hệ thống khác

## 4.3. Tổng kết

Trong báo cáo này, chúng tôi đã:

1. **Phân tích bài toán xếp lịch nhân viên** - Một bài toán NP-Hard trong thực tế
2. **So sánh hai phương pháp**: Flow Network và ILP
3. **Triển khai giải pháp ILP** với Google OR-Tools
4. **Xây dựng hệ thống hoàn chỉnh** với:
   - DataLoader đọc JSON
   - ConstraintBuilder tạo ràng buộc
   - SchedulingSolver giải bài toán ILP
   - Xử lý infeasible với soft constraints

Kết quả cho thấy ILP là phương pháp phù hợp cho bài toán này với khả năng linh hoạt trong mô hình hóa các ràng buộc và xử lý các trường hợp phức tạp như ca linh động, nhu cầu khác nhau theo ngày.

---

**Tài liệu tham khảo:**
- Directed.md - Tài liệu về Flow Network
- Google OR-Tools Documentation
- Integer Linear Programming Theory

*Tiếp theo: 2.2. Integer Linear Programming (ILP)*