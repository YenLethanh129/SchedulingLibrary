# Phân Tích Thuật Toán Xếp Lịch - SchedulingSolver

## 1. TỔNG QUAN: TÍNH TOÁN CHO CẢ TUẦN HAY 1 NGÀY?

**Câu trả lời: SchedulingSolver tính toán cho CẢ TUẦN (7 ngày) trong một lần chạy duy nhất.**

### Cách Hoạt Động:

```
┌─────────────────────────────────────────────────────────────┐
│  SchedulingSolver.solve()                                   │
│  ↓                                                           │
│  Tạo biến X[employee, shift, role] cho TẤT CẢ shifts       │
│  (bao gồm shifts của cả 7 ngày)                            │
│  ↓                                                           │
│  Giải bài toán ILP MỘT LẦN cho toàn bộ tuần               │
│  ↓                                                           │
│  Trả về SchedulingSolution chứa lịch của CẢ TUẦN          │
└─────────────────────────────────────────────────────────────┘
```

### Bằng Chứng:

1. **Shifts có dayOfWeek (0-6)**: Mỗi shift được gắn với một ngày cụ thể trong tuần
2. **ConstraintBuilder.buildShiftLimitConstraints**: Tạo ràng buộc riêng cho MỖI NGÀY (0-6)
3. **EmployeeSchedule.assignmentsByDay**: Lưu trữ assignments theo Map<dayOfWeek, List<Assignment>>

---

## 2. CẤU TRÚC DỮ LIỆU - ENTITY RELATIONSHIP

```
┌─────────────────────────────────────────────────────────────────────┐
│                     SCHEDULING PROBLEM                              │
│                                                                     │
│  ┌──────────────┐      ┌──────────────┐      ┌──────────────┐    │
│  │  Employee    │      │    Role      │      │    Shift     │    │
│  ├──────────────┤      ├──────────────┤      ├──────────────┤    │
│  │ id           │      │ id           │      │ id           │    │
│  │ name         │      │ name         │      │ startHour    │    │
│  │ skills[]     │◄────►│ minDemand    │      │ duration     │    │
│  │ availability │      └──────────────┘      │ dayOfWeek    │    │
│  │  [day][start]│                            │ coveredHours │    │
│  │  [day][end]  │                            └──────────────┘    │
│  └──────────────┘                                   │             │
│         │                                           │             │
│         │                                           │             │
│         └───────────────┬───────────────────────────┘             │
│                         │                                         │
│                         ▼                                         │
│              ┌──────────────────────┐                            │
│              │  Decision Variable   │                            │
│              │  X[e, s, r]         │                            │
│              │  ∈ {0, 1}           │                            │
│              └──────────────────────┘                            │
│                         │                                         │
│                         ▼                                         │
│              ┌──────────────────────┐                            │
│              │ Demand Matrix        │                            │
│              │ D[role, hour]        │                            │
│              │ (áp dụng cho mỗi    │                            │
│              │  ngày trong tuần)    │                            │
│              └──────────────────────┘                            │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 3. LUỒNG DỮ LIỆU QUA THUẬT TOÁN

### Bước 1: Tải Dữ Liệu (DataLoader)

```
JSON Input
    │
    ├─► Employees (40 nhân viên)
    │   └─► Availability cho mỗi ngày (0-6)
    │
    ├─► Roles (5 vai trò: TN, QL, PV, BT, PB)
    │
    ├─► Shifts
    │   ├─► Nếu có shifts trong JSON:
    │   │   └─► Tạo 7 bản sao (S1_day0, S1_day1, ..., S1_day6)
    │   │
    │   └─► Nếu KHÔNG có shifts:
    │       └─► generateFlexibleShifts()
    │           └─► Tạo shifts cho MỖI NGÀY (0-6)
    │               └─► FLEX_E01_day0_6h8, FLEX_E01_day1_6h8, ...
    │
    └─► Demand Matrix D[role, hour]
        └─► Áp dụng GIỐNG NHAU cho mỗi ngày trong tuần
```

### Bước 2: Tạo Biến Quyết Định (SchedulingSolver.createVariables)

```
Với mỗi Employee (e):
    Với mỗi Shift (s):  ◄─── Bao gồm shifts của CẢ 7 NGÀY
        Với mỗi Role (r):
            Nếu employee có skill cho role:
                Tạo biến X[e, s, r] ∈ {0, 1}

Ví dụ:
- X[E01, S1_day0, TN] = 1  → E01 làm shift S1 vào Thứ 2 với vai trò Thu ngân
- X[E01, S1_day1, TN] = 0  → E01 KHÔNG làm shift S1 vào Thứ 3
- X[E01, S2_day2, TN] = 1  → E01 làm shift S2 vào Thứ 4 với vai trò Thu ngân
```

### Bước 3: Xây Dựng Ràng Buộc (ConstraintBuilder)

#### Ràng Buộc 1: Đáp Ứng Nhu Cầu (buildDemandConstraints)

```
Với mỗi Role (r):
    Với mỗi Hour (0-23):
        Σ_e Σ_s (X[e,s,r] * W[s,t]) >= D[r,t]
        
        Trong đó:
        - W[s,t] = 1 nếu shift s bao phủ giờ t
        - D[r,t] = nhu cầu cho role r tại giờ t
        
        ⚠️ LƯU Ý: Ràng buộc này áp dụng cho MỖI NGÀY
        vì mỗi shift đã có dayOfWeek riêng
```

#### Ràng Buộc 2: Giới Hạn Ca (buildShiftLimitConstraints)

```
Với mỗi Employee (e):
    Với mỗi Day (0-6):  ◄─── QUAN TRỌNG: Ràng buộc theo NGÀY
        Σ_s Σ_r X[e,s,r] <= 1
        (chỉ tính các shifts có dayOfWeek = day)
        
Ý nghĩa: Mỗi nhân viên chỉ làm TỐI ĐA 1 CA MỖI NGÀY
```

#### Ràng Buộc 3: Kỹ Năng (buildSkillConstraints)

```
Với mỗi (e, s, r):
    Nếu employee KHÔNG có skill cho role:
        X[e,s,r] = 0
```

### Bước 4: Giải Bài Toán ILP

```
MPSolver.solve()
    │
    ├─► Tìm giá trị tối ưu cho TẤT CẢ biến X[e,s,r]
    │   (bao gồm cả 7 ngày)
    │
    └─► Trả về: OPTIMAL / FEASIBLE / INFEASIBLE
```

### Bước 5: Xây Dựng Kết Quả (buildSolution)

```
Với mỗi Employee:
    Tạo EmployeeSchedule
    │
    └─► assignmentsByDay: Map<Integer, List<ShiftAssignment>>
        │
        ├─► day 0 (Thứ 2): [S1_day0 as TN]
        ├─► day 1 (Thứ 3): [S3_day1 as TN]
        ├─► day 2 (Thứ 4): []
        ├─► day 3 (Thứ 5): [S2_day3 as TN]
        ├─► day 4 (Thứ 6): []
        ├─► day 5 (Thứ 7): [S1_day5 as TN]
        └─► day 6 (CN):    [S4_day6 as TN]
```

---

## 4. LƯU TRỮ DỮ LIỆU TUẦN

### Có, Dữ Liệu Tuần Được Lưu Trữ Đầy Đủ!

```java
// SchedulingSolution.java
public class SchedulingSolution {
    private Map<Employee, EmployeeSchedule> schedules;
    // ↑ Chứa lịch của TẤT CẢ nhân viên cho CẢ TUẦN
}

// EmployeeSchedule.java
public class EmployeeSchedule {
    private Map<Integer, List<ShiftAssignment>> assignmentsByDay;
    // ↑ Key: dayOfWeek (0-6)
    // ↑ Value: Danh sách các ca làm việc trong ngày đó
}

// ShiftAssignment.java
public static class ShiftAssignment {
    private Shift shift;      // Chứa startHour, duration, dayOfWeek
    private Role role;        // Vai trò làm việc
}
```

### Cách Truy Xuất Dữ Liệu Tuần:

```java
// Lấy lịch của một nhân viên
EmployeeSchedule schedule = solution.getScheduleForEmployee(employee);

// Lấy lịch của một ngày cụ thể
List<ShiftAssignment> mondayShifts = schedule.getAssignmentsForDay(0);  // Thứ 2
List<ShiftAssignment> tuesdayShifts = schedule.getAssignmentsForDay(1); // Thứ 3
// ... và tiếp tục cho các ngày khác

// Lấy tổng giờ làm việc trong tuần
int totalHours = schedule.getTotalHours();
```

---

## 5. TẠI SAO CHỈ MỘT SỐ NHÂN VIÊN LÀM VIỆC?

### Nguyên Nhân:

1. **Hàm Mục Tiêu**: Minimize Σ (giờ làm việc)
   - Solver cố gắng dùng ÍT NHÂN VIÊN NHẤT có thể
   - Ưu tiên nhân viên làm ca dài (8 giờ) hơn ca ngắn (5 giờ)

2. **Nhu Cầu Thấp**: 
   - Chỉ cần 9 nhân viên/giờ (2+1+2+1+3)
   - Với 40 nhân viên, chỉ cần ~25% làm việc

3. **Tối Ưu Hóa**:
   - Một nhân viên làm 8 giờ = 8 giờ coverage
   - Hai nhân viên làm 5 giờ = 10 giờ coverage (lãng phí 2 giờ)

### Ví Dụ Minh Họa:

```
Nhu cầu: 2 Thu ngân từ 6:00-22:00 (17 giờ)

Giải pháp tối ưu:
- Nhân viên A: 6-14 (8 giờ)
- Nhân viên B: 11-19 (8 giờ)  
- Nhân viên C: 14-22 (8 giờ)
→ Tổng: 24 giờ làm việc

Giải pháp không tối ưu:
- 6 nhân viên làm 5 giờ mỗi người
→ Tổng: 30 giờ làm việc (lãng phí 6 giờ)
```

---

## 6. KẾT LUẬN

### ✅ SchedulingSolver TÍNH TOÁN CHO CẢ TUẦN:
- Một lần chạy solve() xử lý tất cả 7 ngày
- Mỗi shift có dayOfWeek riêng (0-6)
- Ràng buộc "1 ca/ngày" áp dụng cho MỖI NGÀY

### ✅ DỮ LIỆU TUẦN ĐƯỢC LƯU TRỮ ĐẦY ĐỦ:
- EmployeeSchedule.assignmentsByDay: Map<day, List<Assignment>>
- Có thể truy xuất lịch của bất kỳ ngày nào (0-6)
- Tổng giờ làm việc được tính cho cả tuần

### ✅ HIỆU SUẤT:
- Test Case 1: 42 shifts (6 shifts × 7 days) → 122ms
- Test Case 2: 2,520 shifts (dynamic) → 3,213ms
- Cả hai đều OPTIMAL và hiển thị đầy đủ 7 ngày

### 📊 BIỂU ĐỒ TỔNG QUAN:

```
INPUT (JSON)                PROCESSING                    OUTPUT
─────────────              ──────────────                ─────────
                                                         
Employees (40)  ──┐                                     ┌─► Monday Schedule
Roles (5)       ──┼──► SchedulingSolver.solve()  ──────┼─► Tuesday Schedule
Shifts (6-2520) ──┤     │                               ├─► Wednesday Schedule
Demand Matrix   ──┘     ├─► Create Variables           ├─► Thursday Schedule
                        ├─► Build Constraints          ├─► Friday Schedule
                        ├─► Solve ILP (SCIP)           ├─► Saturday Schedule
                        └─► Build Solution             └─► Sunday Schedule
                        
                        ⏱️ Time: 122ms - 3,213ms
                        📊 Result: OPTIMAL
                        👥 Employees Used: ~10-15/40
                        ⏰ Total Hours: 144-162
```

---

## 7. KHUYẾN NGHỊ

Nếu muốn nhiều nhân viên làm việc hơn:

1. **Tăng Demand**: Thay đổi demand trong JSON
2. **Thêm Ràng Buộc**: Min/max employees per day
3. **Đổi Objective**: Maximize employee utilization thay vì minimize hours
4. **Thêm Fairness**: Đảm bảo phân bổ công bằng giữa các nhân viên

---

*Tài liệu này được tạo tự động để giải thích cách SchedulingSolver xử lý dữ liệu tuần.*
