## VietAuto 0.7.2 Beta 1

- Khi xe vừa kết nối, VietAuto kiểm tra lại khả năng mở dịch vụ qua phiên ADB hiện có.
- Khi thư viện báo phải kết nối lại hoặc gặp lỗi vào ra lúc mở luồng, VietAuto bỏ phiên hỏng và giữ khóa ghép đôi. Trong phiên chiếu, ứng dụng tìm lại cổng ADB trong khoảng 75 giây nếu đang bật gỡ lỗi không dây và chưa tạm dừng tự kết nối.
- Đổi thông báo lỗi mở ô để không báo nhầm thiếu quyền Shizuku.

Nếu mạng thay đổi và Android chưa mở cổng, hãy kiểm tra **Gỡ lỗi không dây** trên điện thoại khi xe đang đỗ. Chỉ xác nhận mạng bạn tin dùng. Khi có cổng, chọn **Kết nối lại** trong VietAuto rồi mở lại ô. Không cần xóa khóa khi chỉ thay đổi cổng.

Tính năng **Giữ từng màn hình ảo hoạt động** vẫn đang thử nghiệm. Khi bật trên Android 17, ADB có thể tạo liên kết truyền ứng dụng riêng dưới tài khoản shell. Liên kết có thể còn sau khi gỡ ứng dụng. Nội dung trên xe có thể tiếp tục hiện khi điện thoại khóa.
