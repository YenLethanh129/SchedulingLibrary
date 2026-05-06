package com.scheduling.util;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.scheduling.model.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scheduling.model.Employee;
import com.scheduling.model.SchedulingProblem;
import com.scheduling.model.Shift;

/**
 * Tải dữ liệu đầu vào từ file JSON.
 */
public class DataLoader {
    private static final Logger logger = LoggerFactory.getLogger(DataLoader.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Tải bài toán từ file JSON.
     * Định dạng JSON:
     * {
     *   "employees": [
     *     {
     *       "id": "E1", 
     *       "name": "Alice", 
     *       "skills": ["R1", "R2"], 
     *       "availability": {                           // Định dạng cũ (áp dụng cho toàn tuần)
     *         "start": 6, 
     *         "end": 18
     *       }
     *     },
     *     {
     *       "id": "E2", 
     *       "name": "Bob", 
     *       "skills": ["R1", "R3"],
     *       "availability": {                         // Định dạng mới (tuần)
     *         "weekly": {                             // Khung giờ giống nhau cho toàn tuần
 *                       "start": 8,
 *                       "end": 16
 *                     },
 *                     "monday": {                   // Khung giờ cụ thể cho Monday (ghi đè weekly)
 *                       "start": 9,
 *                       "end": 17
 *                     }
     *                   }
     *                 ]
     *   },
     *   "roles": [
     *     {"id": "R1", "name": "Cashier", "minDemand": 2}
     *   ],
     *   "shifts": [
     *     {"id": "S1", "startHour": 6, "duration": 8}
     *   ],
     *   "demand": {
     *     "R1": {"6": 2, "7": 2, ...}
     *   }
     * }
     * 
     * Nếu không có trường "availability", sẽ sử dụng mặc định 0-23
     * Nếu có trường "shifts" trong JSON và không rỗng, sẽ sử dụng shifts đó thay vì tạo linh hoạt
     * 
     * Trong trường "availability":
     *   Định dạng cũ (để tương thích ngược):
     *     - "start": giờ bắt đầu sẵn sàng làm việc (0-23)
     *     - "end": giờ kết thúc sẵn sàng làm việc (0-23), phải lớn hơn start
     *   Định dạng mới:
     *     - "weekly": {"start": X, "end": Y} - Áp dụng cho toàn tuần
     *     - "monday", "tuesday", ..., "sunday": {"start": X, "end": Y} - Áp dụng cho ngày cụ thể
     */
    public static SchedulingProblem loadFromJson(String filePath) throws IOException {
        logger.info("Loading problem from JSON file: {}", filePath);

        @SuppressWarnings("unchecked")
        Map<String, Object> data = objectMapper.readValue(new File(filePath), Map.class);

        SchedulingProblem problem = new SchedulingProblem();

        // Tải Roles
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> roleList = (List<Map<String, Object>>) data.get("roles");
        Map<String, Role> roleMap = new HashMap<>();
        if (roleList != null) {
            for (Map<String, Object> roleData : roleList) {
                String id = (String) roleData.get("id");
                String name = (String) roleData.get("name");
                Integer minDemand = ((Number) roleData.get("minDemand")).intValue();
                Role role = new Role(id, name, minDemand);
                problem.addRole(role);
                roleMap.put(id, role);
            }
        }

        // Kiểm tra xem có shifts được định nghĩa sẵn trong JSON không
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> shiftList = (List<Map<String, Object>>) data.get("shifts");
        Map<String, Shift> shiftMap = new HashMap<>();
        if (shiftList != null && !shiftList.isEmpty()) {
            // Sử dụng các ca cố định được định nghĩa trong JSON
            // Tạo 7 bản sao của mỗi ca (một cho mỗi ngày trong tuần)
            for (Map<String, Object> shiftData : shiftList) {
                String id = (String) shiftData.get("id");
                Integer startHour = ((Number) shiftData.get("startHour")).intValue();
                Integer duration = ((Number) shiftData.get("duration")).intValue();
                
                // Tạo shift cho mỗi ngày trong tuần (0-6)
                for (int dayOfWeek = 0; dayOfWeek < 7; dayOfWeek++) {
                    String dayShiftId = id + "_day" + dayOfWeek;
                    Shift shift = new Shift(dayShiftId, startHour, duration, dayOfWeek);
                    problem.addShift(shift);
                    shiftMap.put(dayShiftId, shift);
                }
            }
        }
        // Note: Flexible shift generation will happen after employees are loaded

        // Tải Employees
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> employeeList = (List<Map<String, Object>>) data.get("employees");
        if (employeeList != null) {
            for (Map<String, Object> empData : employeeList) {
                String id = (String) empData.get("id");
                String name = (String) empData.get("name");
                Employee emp = new Employee(id, name);

                @SuppressWarnings("unchecked")
                 List<String> skills = (List<String>) empData.get("skills");
                  if (skills != null) {
                      for (String roleId : skills) {
                          if (roleMap.containsKey(roleId)) {
                              emp.addSkill(roleMap.get(roleId));
                          }
                      }
                  }
                 
               // Đọc availability nếu có - hỗ trợ nhiều cấu trúc JSON
               // 1. availability.monday/tuesday/...
               // 2. dayWorkTime.workTimeMap.Monday/Tuesday/...
               @SuppressWarnings("unchecked")
               Map<String, Object> availability = (Map<String, Object>) empData.get("availability");
               @SuppressWarnings("unchecked")
               Map<String, Object> dayWorkTime = (Map<String, Object>) empData.get("dayWorkTime");

               if (availability != null || dayWorkTime != null) {
                   boolean hasDaySpecificAvailability = false;

                   // Ưu tiên cấu trúc mới: dayWorkTime -> workTimeMap -> Monday
                   if (dayWorkTime != null && dayWorkTime.containsKey("workTimeMap")) {
                       @SuppressWarnings("unchecked")
                       Map<String, Object> workTimeMap = (Map<String, Object>) dayWorkTime.get("workTimeMap");
                       if (workTimeMap != null) {
                           String[] jsonDays = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
                           for (int dayIdx = 0; dayIdx < 7; dayIdx++) {
                               String dayKey = jsonDays[dayIdx];
                               if (workTimeMap.containsKey(dayKey)) {
                                   hasDaySpecificAvailability = true;
                                   @SuppressWarnings("unchecked")
                                   Map<String, Object> dayAvailability = (Map<String, Object>) workTimeMap.get(dayKey);
                                   if (dayAvailability != null) {
                                       Object startObj = dayAvailability.get("startTime");
                                       Object endObj = dayAvailability.get("endTime");
                                       if (startObj != null && endObj != null) {
                                           // JSON có thể là số thập phân, làm tròn xuống cho start và lên cho end
                                           double startDouble = ((Number) startObj).doubleValue();
                                           double endDouble = ((Number) endObj).doubleValue();
                                           int start = (int) Math.floor(startDouble);
                                           int end = (int) Math.ceil(endDouble);
                                           emp.setAvailability(dayIdx, start, end);
                                       }
                                   }
                               }
                           }
                       }
                   }

                   // Fallback: cấu trúc cũ availability.monday/tuesday/...
                   if (!hasDaySpecificAvailability && availability != null) {
                       String[] days = {"monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"};
                       for (int dayIdx = 0; dayIdx < 7; dayIdx++) {
                           String dayKey = days[dayIdx];
                           if (availability.containsKey(dayKey)) {
                               hasDaySpecificAvailability = true;
                               @SuppressWarnings("unchecked")
                               Map<String, Object> dayAvailability = (Map<String, Object>) availability.get(dayKey);
                               if (dayAvailability != null) {
                                   Object startObj = dayAvailability.get("start");
                                   Object endObj = dayAvailability.get("end");
                                   if (startObj != null && endObj != null) {
                                       int start = ((Number) startObj).intValue();
                                       int end = ((Number) endObj).intValue();
                                       emp.setAvailability(dayIdx, start, end);
                                   }
                               }
                           }
                       }
                   }

                   // Nếu không có day-specific availability, kiểm tra weekly hoặc simple format
                   if (!hasDaySpecificAvailability && availability != null) {
                       if (availability.containsKey("weekly")) {
                           @SuppressWarnings("unchecked")
                           Map<String, Object> weekly = (Map<String, Object>) availability.get("weekly");
                           if (weekly != null) {
                               Object startObj = weekly.get("start");
                               Object endObj = weekly.get("end");
                               if (startObj != null && endObj != null) {
                                   int start = ((Number) startObj).intValue();
                                   int end = ((Number) endObj).intValue();
                                   emp.setWeeklyAvailability(start, end);
                               }
                           }
                       } else {
                           Object startObj = availability.get("start");
                           Object endObj = availability.get("end");
                           if (startObj != null && endObj != null) {
                               int start = ((Number) startObj).intValue();
                               int end = ((Number) endObj).intValue();
                               emp.setWeeklyAvailability(start, end);
                           }
                       }
                   }
               }

                problem.addEmployee(emp);
            }
        }

        loadDemandWithDaySupport(data, roleMap, problem);

        // Tạo các ca linh hoạt nếu không có shifts được định nghĩa trong JSON
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> shiftListCheck = (List<Map<String, Object>>) data.get("shifts");
        if ((shiftListCheck == null || shiftListCheck.isEmpty()) && !problem.getEmployees().isEmpty()) {
            Map<String, Shift> flexibleShifts = generateFlexibleShifts(problem);
            for (Shift shift : flexibleShifts.values()) {
                problem.addShift(shift);
            }
        }

        logger.info("Successfully loaded problem: {}", problem);
        return problem;
    }

    /**
     * Load demand với hỗ trợ format theo ngày.
     * Format 1 (cũ): demand[role][hour] = demand (áp dụng cho tất cả các ngày)
     * Format 2 (mới): demand[role][day][shift] = demand (theo ngày cụ thể)
     */
    @SuppressWarnings("unchecked")
    private static void loadDemandWithDaySupport(
            Map<String, Object> data,
            Map<String, Role> roleMap,
            SchedulingProblem problem) {
        
        Object demandObj = data.get("demand");
        if (demandObj == null) return;
        
        // Kiểm tra format: nếu có key "monday" hoặc "tuesday" ở level 2 -> format mới
        if (demandObj instanceof Map) {
            Map<String, Object> demandMap = (Map<String, Object>) demandObj;
            String[] dayKeys = {"monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"};
            
            // Lấy một role sample để check
            Object sampleRole = demandMap.get("TN");
            if (sampleRole instanceof Map) {
                Map<String, Object> sampleMap = (Map<String, Object>) sampleRole;
                boolean hasDayFormat = sampleMap.containsKey("monday") || sampleMap.containsKey("tuesday");
                
                if (hasDayFormat) {
                    // Format mới: demand[role][day][shift/hour] = demand
                    for (String roleId : demandMap.keySet()) {
                        Role role = roleMap.get(roleId);
                        if (role == null) continue;
                        
                        Map<String, Object> roleDemand = (Map<String, Object>) demandMap.get(roleId);
                        for (int dayIdx = 0; dayIdx < 7; dayIdx++) {
                            String dayKey = dayKeys[dayIdx];
                            if (!roleDemand.containsKey(dayKey)) continue;
                            
                            Map<String, Number> shiftDemand = (Map<String, Number>) roleDemand.get(dayKey);
                            for (String shiftKey : shiftDemand.keySet()) {
                                int demand = shiftDemand.get(shiftKey).intValue();
                                int hour = parseShiftKey(shiftKey);
                                if (hour >= 0) {
                                    problem.setDemand(role, dayIdx, hour, demand);
                                }
                            }
                        }
                    }
                    return;
                }
            }
        }
        
        // Format cũ: demand[role][hour] = demand (áp dụng cho tất cả các ngày)
        Map<String, Map<String, Number>> oldFormat = (Map<String, Map<String, Number>>) demandObj;
        for (String roleId : oldFormat.keySet()) {
            Role role = roleMap.get(roleId);
            if (role == null) continue;
            
            Map<String, Number> hourDemand = oldFormat.get(roleId);
            for (String hourStr : hourDemand.keySet()) {
                int hour = Integer.parseInt(hourStr);
                int demand = hourDemand.get(hourStr).intValue();
                problem.setDemand(role, hour, demand);
            }
        }
    }

    /**
     * Parse shift key (S1, S2, S3, S4 hoặc số giờ 6,12,18) thành giờ.
     */
    private static int parseShiftKey(String key) {
        if (key == null) return -1;
        
        // Nếu là số, parse trực tiếp
        if (key.matches("\\d+")) {
            return Integer.parseInt(key);
        }
        
        // Parse S1->6, S2->12, S3->18, S4->9,...
        String num = key.replaceAll("[^0-9]", "");
        if (!num.isEmpty()) {
            int shiftNum = Integer.parseInt(num);
            if (shiftNum >= 1 && shiftNum <= 3) {
                return (shiftNum - 1) * 6 + 6;
            }
            // S4 = 9 giờ (ca đặc biệt)
            if (shiftNum == 4) {
                return 9;
            }
        }
        return -1;
    }

    /**
     * Tạo các ca linh hoạt dựa trên lịch đăng ký của nhân viên.
     * Store hours: 6-24 (cố định).
     * Mỗi ca có duration 5-8 tiếng, đảm bảo >= 5 tiếng.
     * Start times: bất kỳ trong khung giờ của nhân viên, nhưng đảm bảo:
     *   - start >= 6 (store open)
     *   - end <= 24 (store close)
     *   - end <= empEnd (employee availability)
     * 
     * OPTIMIZED: Chỉ tạo các ca phổ biến (5h và 8h) để giảm số lượng shifts
     */
    private static Map<String, Shift> generateFlexibleShifts(SchedulingProblem problem) {
        Map<String, Shift> shiftMap = new HashMap<>();

        final int STORE_OPEN = 6;
        final int STORE_CLOSE = 24;
        final int MIN_DURATION = 5;
        final int MAX_DURATION = 8;

        for (Employee emp : problem.getEmployees()) {
            for (int dayOfWeek = 0; dayOfWeek < 7; dayOfWeek++) {
                int empStart = emp.getAvailabilityStart(dayOfWeek);
                int empEnd = emp.getAvailabilityEnd(dayOfWeek);

                // Nếu thời gian bắt đầu >= kết thúc -> Bỏ qua
                if (empStart >= empEnd) continue;

                int actualStart = Math.max(empStart, STORE_OPEN);
                int actualEnd = Math.min(empEnd, STORE_CLOSE);

                // Nếu tổng thời gian rảnh nhỏ hơn ca tối thiểu (5h) -> Không thể làm
                if (actualEnd - actualStart < MIN_DURATION) continue;

                // TẠO TẤT CẢ TỔ HỢP CA LÀM VIỆC CÓ THỂ
                // Chạy từng giờ bắt đầu có thể
                for (int startHour = actualStart; startHour <= actualEnd - MIN_DURATION; startHour++) {
                    // Chạy từng độ dài ca từ 5 đến 8 tiếng
                    for (int duration = MIN_DURATION; duration <= MAX_DURATION; duration++) {
                        int endTime = startHour + duration;

                        // RÀNG BUỘC CỨNG: Ca phải kết thúc trước lúc đóng cửa và trước lúc nhân viên bận
                        if (endTime > STORE_CLOSE || endTime > actualEnd) {
                            continue;
                        }

                        // Định danh ID ca làm việc rõ ràng
                        String shiftId = "FLEX_" + emp.getId() + "_day" + dayOfWeek + "_" + startHour + "h" + duration;
                        Shift shift = new Shift(shiftId, startHour, duration, dayOfWeek);
                        shiftMap.put(shiftId, shift);
                    }
                }
            }
        }
        return shiftMap;
    }
}
