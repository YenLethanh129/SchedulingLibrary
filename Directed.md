1. BÀI TOÁN
   Đề bài: 1 cửa hàng kinh doanh JolliMonkey trong chuỗi cửa hàng kinh doanh F&B có khoảng 40 nhân viên. Những người quản lý cửa hàng rất tốn thời gian và cực nhọc trong việc sắp xếp lịch cho toàn bộ nhân viên. Trong cửa hàng có những vị trí khác nhau và số lượng khác nhau trong 1 ca, cụ thể trong 1 ca cửa hàng cần có tối thiểu 1 Quản lý, 2 Thu Ngân, 2 Phục Vụ, 1 Bếp Trưởng và 3 Phụ Bếp. Cửa hàng mở cửa từ 6-24h và được chia ca làm việc theo 2 hướng sau.

- 1. Các ca được quản lý chia cố định (6-12, 12-18, 18-24)
- 2. Các ca linh động kéo dài 5-8 tiếng được chia cắt bởi giờ đăng kí của nhân viên.
     Hãy tính và sắp xếp nhân viên đi làm cho hợp lý theo lịch đăng ký của nhân viên.

2. LỰA CHỌN THUẬT TOÁN
   2.1. Đồ thị có hướng (Directed Graph) kết hợp khái niệm Mạng luồng (Flow Network).
   Khi gặp các bài toán liên quan tới phân chia công việc, lịch thi, lịch học sao cho không xung đột lịch nào (2 môn thi không trùng lịch, không làm 2 ca liên tiếp hay thời khóa biểu trường học). Ta nghĩ ngay tới ứng dụng của đồ thị có hướng và ứng dụng Graph Coloring trong lý thuyết đồ thị.  
   Lớp 1: Cạnh từ Nguồn S => Nhân viên Ei
   • Ý nghĩa: Giới hạn số giờ làm việc tối đa của một nhân viên trong ngày.
   • Sức chứa: C(S, Ei) = 8 (Nếu nhân viên đó chỉ được phép làm tối đa 8 tiếng/ngày).
   Lớp 2: Cạnh từ Nhân viên Ei => Khung giờ Hi
   • Ý nghĩa: Nhân viên Ei rảnh và có thể làm việc tại khung giờ Ei. (Nếu bận, sẽ không có cạnh nối).
   • Sức chứa: C(Ei, Hj) = 1 (Vì trong 1 ca làm việc, 1 khung giờ, một nhân viên chỉ đóng góp đúng 1 tiếng làm việc).
   Lớp 3: Cạnh từ Khung giờ Hj => Đích T
   • Ý nghĩa: Nhu cầu nhân sự (Demand) của quán tại khung giờ đó.
   • Sức chứa: C(Hj, T) = Dj (Ví dụ: ca 1 cần 5 người thì sức chứa cạnh này là 5).
   Sau khi xây dựng xong đồ thị, ta áp dụng thuật toán Tìm luồng cực đại (Max Flow).
   Thuật toán sẽ liên tục tìm các "Đường tăng luồng" (Augmenting Paths) từ S đến T và đẩy dòng chảy qua đó cho đến khi không thể đẩy thêm được nữa.
   Đánh giá tính hợp lệ (Correctness Check):
   Gọi Fmax là Luồng cực đại tìm được. Gọi Dtotal là tổng nhu cầu nhân sự của cả ngày (Tổng sức chứa các cạnh đổ vào T.
   • Nếu Fmax = Dtotal Bài toán được giải quyết hoàn hảo 100%. Quán có đủ người cho mọi khung giờ.
   • Nếu Fmax < Dtotal Thuật toán chứng minh toán học rằng với lịch rảnh hiện tại, chắc chắn sẽ thiếu người, và nó đã đưa ra phương án ít thiếu người nhất có thể.
3. Phân tích độ phức tạp (Time Complexity)
   Với thuật toán Edmonds-Karp (sử dụng BFS để tìm đường tăng luồng), độ phức tạp thời gian là O(V.E2)
   • Số đỉnh V ~ 100 (Nhân viên)+ 16 (Giờ)+ 2 (S, T)= 118
   • Với số lượng đỉnh và cạnh nhỏ như vậy, thời gian chạy trên thực tế chỉ mất vài mili-giây (so với hàng giờ nếu dùng Backtracking). Đây là minh chứng tuyệt vời cho việc chọn đúng cấu trúc dữ liệu và thuật toán giúp tối ưu hiệu năng.
