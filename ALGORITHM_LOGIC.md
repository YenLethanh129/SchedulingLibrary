# Logic Giải Thuật Xếp lịch Nhân viên

## Tổng quan
Bài toán xếp lịch nhân viên được giải quyết bằng Integer Linear Programming (ILP) sử dụng Google OR-Tools. Mục tiêu là tối thiểu hóa tổng số giờ làm việc của tất cả nhân viên trong khi đáp ứng tất cả các ràng buộc về nhu cầu nhân sự và khả năng của nhân viên.

## Các thành phần chính của bài toán

### 1. Biến quyết định
- X[e,s,r] = 1 nếu nhân viên e được assegn để làm việc trong ca s với vai trò r
- X[e,s,r] = 0 nếu không
- Chỉ tạo biến khi nhân viên e có kỹ năng cho vai trò r

### 2. Hàm mục tiêu
- Minimize: Z = Σ_e Σ_s Σ_r (C_s * X[e,s,r])
- Trong đó C_s là duración của ca s (số giờ làm việc)
- Nghĩa là chúng ta пытаемся minimize tổng số giờ làm việc của tất cả nhân viên

### 3. Các ràng buộc

#### Ràng buộc 1: Đáp ứng nhu cầu nhân sự
- Σ_e Σ_s (X[e,s,r] * W[s,t]) >= D[r,t] với mọi vai trò r và giờ t
- W[s,t] = 1 nếu giờ t nằm trong ca s, ngược lại W[s,t] = 0
- D[r,t] là nhu cầu tối thiểu về nhân viên có vai trò r tại giờ t
- Nghĩa là tại mỗi giờ t, số nhân viên có vai trò r đang làm việc phải >= nhu cầu tối thiểu

#### Ràng buộc 2: Giới hạn ca làm việc
- Σ_s Σ_r X[e,s,r] <= 1 với mọi nhân viên e
- Nghĩa là mỗi nhân viên chỉ có thể được assegn tối đa 1 ca trong một ngày

#### Ràng buộc 3: Ràng buộc kỹ năng
- X[e,s,r] <= A[e,r] với mọi nhân viên e, ca s, vai trò r
- A[e,r] = 1 nếu nhân viên e có kỹ năng cho vai trò r, ngược lại A[e,r] = 0
- Nghĩa là chỉ можна asign nhân員 e vào vai trò r nếu e có kỹ năng đó

#### Ràng buộc 4: Nhị phân
- X[e,s,r] ∈ {0, 1} với mọi e, s, r
- Biến quyết định chỉ có thể là 0 hoặc 1

## Quy trình giải

1. **Tải dữ liệu**: Đọc file JSON chứa thông tin về nhân viên, vai trò, ca làm việc và nhu cầu
2. **Xây dựng mô hình ILP**:
   - Tạo biến quyết định cho mỗi tổ hợp (nhân viên, ca, vai trò) mà nhân viên có kỹ năng
   - Xây dựng hàm mục tiêu để tối thiểu hóa tổng giờ làm việc
   - Xây dựng các ràng buộc như mô tả ở trên
3. **Giải mô hình**: Sử dụng solver SCIP (hoặc CBC nếu SCIP không có sẵn) với giới hạn thời gian 30 giây
4. **Trích xuất kết quả**: Từ lời giải của solver, xây dựng bảng xếp lịch cho mỗi nhân viên
5. **Xuất kết quả**: Hiển thị kết quả ở định dạng bảng theo yêu cầu

## Đặc điểm của giải pháp

### Tối ưu về giờ làm việc
Vì hàm mục tiêu là minimize tổng giờ làm việc, giải pháp sẽ cố gắng assegn mỗi nhân員 vào ca có thời gian làm việc ngắn nhất có thể mà vẫn đáp ứng được nhu cầu.

### Phân phối cân bằng
Thuật toán cố gắng phân phối ca làm việc sao cho:
- Đáp ứng nhu cầu nhân sự tại mỗi giờ
- Không vượt quá 1 ca/ngày cho mỗi nhân viên
- Chỉ sử dụng nhân viên có kỹ năng phù hợp
- Tối thiểu hóa tổng giờ làm việc

## Thuật toán Cắt Ca trong Hệ thống Xếp lịch Nhân viên

### Tổng quan
Thuật toán cắt ca trong hệ thống này là phần của mô hình Integer Linear Programming (ILP) quyết định xem nhân viên nào sẽ được assegn làm việc trong哪些 ca và với vai trò nào. Thuật toán không "cắt" ca theo cách thường entend (ví dụ: lấy một ca 8 giờ và cắt thành hai ca 4 giờ), mà thay vì đó, nó chọn từ các ca có sẵn được định nghĩa trước trong dữ liệu đầu vào.

### Các ca có sẵn trong hệ thống
Dựa trên file `sample_input.json`, hệ thống có sẵn 8 ca làm việc với các khoảng thời gian và thời lượng sau:

| ID Ca | Giờ bắt đầu | Thời lượng | Khoảng thời gian thực tế |
|-------|------------|------------|--------------------------|
| S1    | 6          | 8 giờ      | 6:00 - 14:00             |
| S2    | 6          | 5 giờ      | 6:00 - 11:00             |
| S3    | 11         | 8 giờ      | 11:00 - 19:00            |
| S4    | 14         | 5 giờ      | 14:00 - 19:00            |
| S5    | 16         | 8 giờ      | 16:00 - 24:00            |
| S6    | 19         | 5 giờ      | 19:00 - 24:00            |
| S7    | 9          | 7 giờ      | 9:00 - 16:00             |
| S8    | 13         | 6 giờ      | 13:00 - 19:00            |

### Cơ chế chọn ca trong thuật toán
Thuật toán chọn ca thông qua biến quyết định `X[e,s,r]` trong mô hình ILP:

1. **Tạo biến**: Cho mỗi tổ hợp (nhân viên e, ca s, vai trò r) mà nhân viên có kỹ năng cho vai trò r, tạo một biến nhị phân `X[e,s,r]`
2. **Hàm mục tiêu**: Minimize tổng số giờ làm việc:
   ```
   Minimize: Z = Σ_e Σ_s Σ_r (C_s * X[e,s,r])
   ```
   Trong đó `C_s` là thời lượng của ca s
3. **Ràng buộc**:
   - Mỗi giờ, đủ nhân viên cho mọi vai trò
   - Mỗi nhân viên tối đa 1 ca/ngày
   - Nhân viên chỉ được assegn vào vai trò họ có kỹ năng
   - Biến là nhị phân (0 hoặc 1)

### Phân tích kết quả thực tế
Trong tất cả các test case hiện tại (sample_input.json, test_case_1.json, test_case_2.json), giải pháp tối ưu chỉ sử dụng các ca sau:

#### Ca được sử dụng (5-8 giờ):
- **S1 (6-14, 8 giờ)**: Ca sáng dài
- **S2 (6-11, 5 giờ)**: Ca sáng ngắn  
- **S3 (11-19, 8 giờ)**: Ca chiều dài
- **S4 (14-19, 5 giờ)**: Ca chiều ngắn
- **S5 (16-24, 8 giờ)**: Ca tối dài
- **S6 (19-24, 5 giờ)**: Ca tối ngắn

#### Ca KHÔNG được sử dụng:
- **S7 (9-16, 7 giờ)**: Ca ngày
- **S8 (13-19, 6 giờ)**: Ca chiều

### Lý do tại sao S7 và S8 không được sử dụng

1. **Tối ưu về giờ làm việc**: Vì hàm mục tiêu là minimize tổng giờ làm việc, thuật toán sẽ ưu tiên sử dụng các ca có thời lượng ngắn hơn khi có thể đáp ứng được nhu cầu. Các ca 5 giờ (S2, S4, S6) được ưu tiên hơn ca 6 giờ và 7 giờ khi đáp ứng đủ nhu cầu.

2. **Cấu trúc nhu cầu**: Trong dữ liệu hiện tại, nhu cầu nhân sự được định dạng_CONSTANT_ từ 6h đến 23h với mức độ부 trong các vai trò khác nhau. Cấu trúc này có thể được đáp ứng hiệu quả hơn bằng cách sử dụng組合 của ca 5 giờ và 8 giờ thay vì cần đến ca 6 giờ hoặc 7 giờ.

3. **Chéo lấn thời gian**: Ca S7 (9-16) và S8 (13-19) có sự chéo lấn đáng kể với các ca khác:
   - S7 chéo lấn với S1 (6-14), S2 (6-11), S3 (11-19)
   - S8 chéo lấn với S3 (11-19), S4 (14-19), S5 (16-24)
   - Khi có thể sử dụng các ca không chéo lấn hoặc chéo lấn ít hơn để đáp ứng nhu stejn thời gian, thuật toán sẽ chọn những choices đó

### Kết luận
Thuật toán cắt ca trong hệ thống này thực chất là một quá trình chọn lựa từ các ca có sẵn để tối thiểu hóa tổng giờ làm việc trong khi đáp ứng tất cả ràng buộc. Không có sự "cắt" ca thực sự như trong común entend - thay vào đó, đó là việc selección óptimal từ các ca có sẵn.

Các ca 6 giờ (S8: 13-19) và 7 giờ (S7: 9-16) hiện không được sử dụng trong các test case vì:
1. Hàm mục tiêu ưu tiên tổng giờ làm việc thấp nhất
2. Các ca 5 giờ và 8 giờ hiện có đủ để đáp ứng cấu trúc nhu cầu
3. Sự chéo lấn thời gian làm cho những ca này không tối ưu trong các trường hợp test hiện tại

Để chứng minh rằng thuật toán có thể sử dụng các ca 6 giờ và 7 giờ, chúng ta cần thiết kế các test case với cấu trúc nhu spécifique sẽ tạo ra tình huống mà việc sử dụng ca 6 giờ hoặc 7 giờ sẽ dẫn đến tổng giờ làm việc thấp hơn so với việc sử dụng tổ hợp các ca 5 giờ và 8 giờ.