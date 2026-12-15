VietAuto VF6 0.2.0 là bản thử nghiệm cho điện thoại Android kết nối màn hình xe qua Android Auto, nền tảng AARE (GPL-3.0).

### Tính năng

- Workspace 1–4 ô với 12 bố cục; kéo đường chia ngang/dọc và lưu kích thước riêng theo bố cục.
- Đổi app ngay trong ô trên xe; danh sách app điện thoại có icon và tìm kiếm, chọn trùng sẽ đổi chỗ.
- Cập nhật trong app qua GitHub Releases của vietho88/Vietauto: ghi chú, tiến độ tải, kiểm tra package/phiên bản/khóa ký và mở trình cài đặt Android.
- Hẹn tắt USB/Wi-Fi debugging khi rời xe, hủy khi kết nối lại, chọn thời gian và tắt ngay.
- Ẩn mục Tùy chọn nhà phát triển, kiểm tra thay đổi ADB và báo lỗi nếu hệ thống không hỗ trợ.
- Bật lại USB debugging sau khởi động khi đã cấp quyền hệ thống; hiển thị riêng trạng thái ADB và Shizuku.

### Cài đặt

Tải `VietAuto-VF6-0.2.0.apk` và cài lên điện thoại. APK dùng cùng package và khóa ký với bản 0.1.0 đã cung cấp, có thể cài đè giữ dữ liệu. Khởi động Shizuku và cho phép VietAuto, sau đó thử hai ô qua USB khi xe đang đỗ.

Ba chính sách gỡ lỗi mặc định tắt. Vào **Gỡ lỗi & cầu nối → Cấp quyền qua Shizuku** để thiết lập. Bật ADB sau khởi động không tự khởi động Shizuku; ẩn mục nhà phát triển không đảm bảo app ngân hàng tương thích.

### Kiểm chứng

1.534 kiểm thử JVM qua, không bỏ qua ca nào; chữ ký APK đã xác minh. Chưa thử trực tiếp trên Samsung S24 Ultra / One UI 9 và VF6. Các app có nội dung được bảo vệ hoặc từ chối màn hình phụ có thể không hiển thị.

Gói mã nguồn và SHA256SUMS được đính kèm. Giấy phép GPL-3.0 và thông báo mã nguồn gốc được giữ trong repo. Không đính kèm khóa ký.
