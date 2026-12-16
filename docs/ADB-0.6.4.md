# VietAuto VF6 0.6.4

Trang chủ ưu tiên kết nối ADB. Đã bỏ hai lối vào Dữ liệu ô tô và Điều khiển nhà thông minh khỏi Cài đặt. Bản này bao gồm cầu nối ADB, dock nhạc và các ô bo tròn của các bản thử 0.6.x.

## Thiết lập một lần khi xe đang đỗ

1. Trên Trang chủ chọn **Kết nối ADB với điện thoại**. Nếu đã ghép đôi, chọn **Tìm và kết nối lại**.
2. Vào **Cài đặt → Gỡ lỗi & cầu nối → Cấp quyền qua ADB**. Quyền hệ thống WRITE_SECURE_SETTINGS cho phép VietAuto thay đổi cài đặt khi ADB đã ngắt. Shizuku là lựa chọn dự phòng.
3. Bật **Tắt gỡ lỗi khi rời xe** và chọn 30, 60, 120 hoặc 300 giây. Khi hết thời gian, VietAuto sẽ tắt gỡ lỗi Wi-Fi, gỡ lỗi USB và Tùy chọn nhà phát triển. Nếu đã bật tính năng này từ bản trước, lưu ý từ bản này cả ba mục sẽ tắt.
4. Muốn tự khôi phục, tắt chế độ ẩn Tùy chọn nhà phát triển rồi bật **Bật lại cả ba khi kết nối xe**. Chế độ này tắt lịch bật lúc khởi động máy.

Kết nối lại trước hạn sẽ hủy lịch tắt. Khi VietAuto nhận phiên xe mới, ứng dụng sẽ thử bật cả ba mục và tìm lại cổng ADB. Chỉ dùng trên xe và mạng tin cậy. Nếu điện thoại yêu cầu xác nhận mạng, hãy xác nhận trên điện thoại. Nếu chưa vào được phiên xe, bật lại gỡ lỗi không dây và kết nối từ Trang chủ.

Chưa thử trực tiếp trên S24 Ultra chạy One UI 9 và VF6. Tham khảo cơ chế cấp quyền một lần của [DevToggle](https://github.com/nourddinak/DevToggle).
