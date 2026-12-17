## VietAuto 0.8.0 · Smart Connect

### Kết nối với xe

- Khi tìm xe qua Bluetooth, VietAuto ưu tiên xe đã kết nối thành công gần nhất trong số các xe tương thích đang kết nối và được phép sử dụng.
- Trang chủ hiển thị tiến trình tìm xe, trạng thái cầu nối ADB và số ô ứng dụng đã mở. Bạn có thể dừng tìm xe trong lúc đang kết nối không dây.
- Với máy đã ghép đôi ADB, VietAuto kiểm tra đường truyền cũ và tự tìm lại cổng trên điện thoại tối đa 4 lần khi mất kết nối. Không cần nhập lại mã nếu Android vẫn giữ liên kết.
- Nếu máy thường mất cổng khi đổi mạng, mở **Cài đặt → Gỡ lỗi & cầu nối → Khởi động lại gỡ lỗi Wi-Fi nếu ADB mất kết nối**. Tùy chọn này cần quyền quản lý cài đặt. VietAuto chỉ thử tắt rồi bật lại sau khi kết nối thất bại, tối đa một lần mỗi phiên và cách lần trước ít nhất 90 giây. Thao tác có thể làm gián đoạn các phiên ADB Wi-Fi khác.
- Nếu Android yêu cầu xác nhận mạng, kiểm tra trên điện thoại. Nếu vẫn chưa kết nối, kiểm tra quyền mạng cục bộ, gỡ lỗi không dây và nút **Kết nối lại ADB**.

### Khôi phục phiên

- **Cài đặt → Kết nối xe → Mở lại các ô khi lên xe** bật sẵn. VietAuto dùng bố cục đã lưu, ứng dụng còn được phép và vị trí ô đã chọn. Tắt để bắt đầu ở bảng điều khiển. Nội dung bên trong từng ứng dụng do ứng dụng đó quản lý.
- Khi màn hình ảo bị gỡ hoặc tiến trình hỗ trợ của một ô dừng, VietAuto có thể thử mở lại riêng ô đó sau 2 giây rồi sau 6 giây nữa. Giới hạn được đặt lại sau 60 giây hoạt động ổn định.
- Nếu hình đứng mà Android không báo lỗi, khi xe đỗ hãy chọn **⋮ → Mở lại ô**. Những ô khác vẫn giữ nguyên. Bộ đếm trên điện thoại phản ánh trạng thái khởi chạy, không đo tốc độ khung hình.

### Cập nhật

Ngắt phiên chiếu, mở **Cài đặt → Cập nhật VietAuto → Kiểm tra cập nhật**, tải bản mới và xác nhận cài đặt. Nếu cài trực tiếp, dùng **VietAuto-0.8.0.apk**. Giữ lại bản cũ để cài đè. Bản này chưa được kiểm thử trực tiếp trên xe.
