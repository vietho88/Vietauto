# VietAuto 0.6.7 beta 1

Thử giữ từng màn hình ảo hoạt động khi điện thoại tắt màn hình. Khi Android từ chối cấu hình đầy đủ, VietAuto thử xin nhóm hiển thị riêng trước khi dùng cấu hình cơ bản. Bản này không đánh thức hay mở khóa điện thoại.

## Kiểm tra trên One UI 9 khi xe đỗ

1. Cài đè lên 0.6.6. Kết nối ADB, vào **Cài đặt → Màn hình đen OLED**, tắt lớp phủ AMOLED để thử khóa thật. Bật **Giữ từng màn hình ảo hoạt động**. Đây là cùng công tắc giữ thức trong cài đặt ứng dụng. Chỉ bật khi chấp nhận nội dung có thể vẫn hiện trên xe lúc điện thoại khóa.
2. Mở lại các ô hoặc kết nối lại xe. Chạy một ứng dụng có hình thay đổi liên tục và một ứng dụng bản đồ. Bấm nút nguồn, chờ 10 giây và quan sát từng ô.
3. Mở khóa rồi quay lại **Màn hình đen OLED → Lần tắt màn hình gần nhất**. Đọc kết quả trước khi thoát VietAuto. Có thể gửi ảnh phần này cùng mô tả ô nào đen.

VietAuto lấy mẫu sau khoảng 1,5 và 5 giây, thử phục hồi một lần nếu cần. Báo cáo lưu trong bộ nhớ, chỉ đếm lần cập nhật hình, không chụp nội dung. Màn hình tĩnh có thể không tạo khung mới. Màn hình có khung mới vẫn có thể hiển thị màu đen. Hệ thống có thể tạm dừng cả ứng dụng khi khóa.

Nếu One UI vẫn dừng hình, dùng lớp phủ AMOLED của 0.6.6 và giữ máy bên mình vì lớp phủ để máy mở khóa. Chưa xác nhận trên S24 Ultra và VF6 thực tế.
