package com.scheduling.util;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
            for (Map<String, Object> shiftData : shiftList) {
                String id = (String) shiftData.get("id");
                Integer startHour = ((Number) shiftData.get("startHour")).intValue();
                Integer duration = ((Number) shiftData.get("duration")).intValue();
                Shift shift = new Shift(id, startHour, duration);
                problem.addShift(shift);
                shiftMap.put(id, shift);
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
                 
              // Đọc availability nếu có
              @SuppressWarnings("unchecked")
              Map<String, Object> availability = (Map<String, Object>) empData.get("availability");
              if (availability != null) {
                  // Kiểm tra xem đây có phải là availability tuần 아닐
                  if (availability.containsKey("weekly")) {
                      // Định dạng mới: availability theo tuần
                      @SuppressWarnings("unchecked")
                      Map<String, Object> weekly = (Map<String, Object>) availability.get("weekly");
                      if (weekly != null) {
                          // Áp dụng cùng khung giờ cho toàn bộ tuần nếu chỉ định
                          Object startObj = weekly.get("start");
                          Object endObj = weekly.get("end");
                          if (startObj != null && endObj != null) {
                              int start = ((Number) startObj).intValue();
                              int end = ((Number) endObj).intValue();
                              emp.setWeeklyAvailability(start, end);
                          }
                      }
                      
                      // Áp dụng availability cụ thể cho từng ngày
                      String[] days = {"monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"};
                      for (int dayIdx = 0; dayIdx < 7; dayIdx++) {
                          String dayKey = days[dayIdx];
                          if (availability.containsKey(dayKey)) {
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
                  } else {
                      // Định dạng cũ: availability đơn giản (áp dụng cho toàn tuần)
                      Object startObj = availability.get("start");
                      Object endObj = availability.get("end");
                      if (startObj != null && endObj != null) {
                          int start = ((Number) startObj).intValue();
                          int end = ((Number) endObj).intValue();
                          emp.setWeeklyAvailability(start, end);
                      }
                  }
              }

                problem.addEmployee(emp);
            }
        }

        // Tải Demand Matrix
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Number>> demandMap = (Map<String, Map<String, Number>>) data.get("demand");
        if (demandMap != null) {
            for (String roleId : demandMap.keySet()) {
                Role role = roleMap.get(roleId);
                if (role != null) {
                    Map<String, Number> hourDemand = demandMap.get(roleId);
                    for (String hourStr : hourDemand.keySet()) {
                        int hour = Integer.parseInt(hourStr);
                        int demand = hourDemand.get(hourStr).intValue();
                        problem.setDemand(role, hour, demand);
                    }
                }
            }
        }

        // Tạo các ca linh hoạt nếu không có shifts được định nghĩa trong JSON
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> shiftListCheck = (List<Map<String, Object>>) data.get("shifts");
        if ((shiftListCheck == null || shiftListCheck.isEmpty()) && !problem.getEmployees().isEmpty()) {
            Map<String, Shift> flexibleShifts = generateFlexibleShifts(problem);
            System.out.println("Generated " + flexibleShifts.size() + " flexible shifts based on employee availability");
            for (Shift shift : flexibleShifts.values()) {
                problem.addShift(shift);
                System.out.println("Added shift: " + shift.getId() + " (" + shift.getStartHour() + "-" + (shift.getStartHour() + shift.getDuration()) + ")");
            }
        }

        logger.info("Successfully loaded problem: {}", problem);
        return problem;
    }

    /**
     * Tạo các ca linh hoạt dựa trên lịch đăng ký của nhân viên.
     * Mỗi nhân viên sẽ có các ca con từ 5-8 giờ trong khung giờ họ đăng ký mỗi ngày.
     * Các ca được tạo sao cho không chồng lappone với nhau cho cùng một nhân viên.
     */
    private static Map<String, Shift> generateFlexibleShifts(SchedulingProblem problem) {
        Map<String, Shift> shiftMap = new HashMap<>();
        int shiftCounter = 1;

        // Với mỗi nhân viên, tạo các ca tiềm năng từ 5-8 giờ trong khung giờ đăng ký của họ cho mỗi ngày
        for (Employee emp : problem.getEmployees()) {
            // Tạo ca cho từng ngày trong tuần
            for (int dayOfWeek = 0; dayOfWeek < 7; dayOfWeek++) {
                int empStart = emp.getAvailabilityStart(dayOfWeek);
                int empEnd = emp.getAvailabilityEnd(dayOfWeek);
                
                // Bỏ qua nếu availability không hợp lệ cho ngày này
                if (empStart >= empEnd) {
                    continue;
                }
                
                // Tạo các ca có độ dài từ 5-8 giờ trong khung giờ [empStart, empEnd] cho ngày này
                // Chiến lược đơn giản: tạo các ca coMemori cực đại (8 giờ) trước, sau đó giảm dần
                // Điều này giúp giảm tổng số ca và tương tự với heuristic
                
                // Đầu tiên, cố gắng tạo ca 8 giờ
                for (int start = empStart; start <= empEnd - 8; start++) {
                    String shiftId = "FLEX_" + emp.getId() + "_day" + dayOfWeek + "_" + shiftCounter++;
                    Shift shift = new Shift(shiftId, start, 8);
                    problem.addShift(shift);
                    shiftMap.put(shiftId, shift);
                }
                
                // Sau đó tạo ca 7 giờ
                for (int start = empStart; start <= empEnd - 7; start++) {
                    String shiftId = "FLEX_" + emp.getId() + "_day" + dayOfWeek + "_" + shiftCounter++;
                    Shift shift = new Shift(shiftId, start, 7);
                    problem.addShift(shift);
                    shiftMap.put(shiftId, shift);
                }
                
                // Sau đó tạo ca 6 giờ
                for (int start = empStart; start <= empEnd - 6; start++) {
                    String shiftId = "FLEX_" + emp.getId() + "_day" + dayOfWeek + "_" + shiftCounter++;
                    Shift shift = new Shift(shiftId, start, 6);
                    problem.addShift(shift);
                    shiftMap.put(shiftId, shift);
                }
                
                // Cuối cùng tạo ca 5 giờ
                for (int start = empStart; start <= empEnd - 5; start++) {
                    String shiftId = "FLEX_" + emp.getId() + "_day" + dayOfWeek + "_" + shiftCounter++;
                    Shift shift = new Shift(shiftId, start, 5);
                    problem.addShift(shift);
                    shiftMap.put(shiftId, shift);
                }
            }
        }

         return shiftMap;
    }
}
