# Ghép đôi ADB ngay trên điện thoại — VietAuto 0.6.1 beta 1

Luồng ghép đôi tương tự [hướng dẫn Shizuku](https://shizuku.rikka.app/guide/setup/): giữ cửa sổ mã trong Cài đặt mở và trả lời mã qua thông báo, không cần chia đôi màn hình hoặc gõ cổng. VietAuto dùng cầu nối riêng, không cần cài Shizuku.

1. Cài APK đè lên VietAuto, mở **Cài đặt → Quyền và cầu nối ADB**.
2. Bấm **Ghép đôi bằng thông báo**, cấp quyền thông báo và mạng lân cận/mạng cục bộ nếu được hỏi. Nếu thông báo bị tắt, bật lại trong Cài đặt rồi bấm Ghép đôi lần nữa.
3. Bấm **Mở Gỡ lỗi không dây trong Cài đặt**, bật Gỡ lỗi không dây. Điện thoại cần kết nối Wi-Fi. Chọn **Ghép nối thiết bị bằng mã** và giữ cửa sổ mã đó mở.
4. Kéo thanh thông báo xuống, mở rộng thông báo **Cầu nối ADB VietAuto**, chọn **Nhập mã ghép đôi**, nhập mã 6 số trên cửa sổ Cài đặt và gửi.
5. VietAuto tự tìm cổng kết nối của chính điện thoại và mở cầu nối. Quay về app, xem trạng thái **Đang kết nối ADB**, rồi thử mở app trong ô và phát âm thanh.

Sau khi khởi động lại điện thoại hoặc VietAuto, bật Gỡ lỗi không dây rồi bấm **Đã ghép đôi: Tìm và kết nối lại**. Không phải ghép đôi lại trừ khi đã quên thiết bị, xóa dữ liệu hoặc thay khóa. Không có tự bật Gỡ lỗi không dây hay tự khởi động cầu nối sau reboot trong bản này.

Việc tìm cổng chạy trong dịch vụ có thông báo, giới hạn 5 phút; có nút **Dừng tìm**. Khi kết nối thành công, dịch vụ tìm cổng dừng và cầu nối hiện có tiếp tục chạy. Cổng ADB được tìm qua mDNS nhưng ADB chỉ kết nối 127.0.0.1; không ghép với thiết bị khác trong mạng. Mã không được lưu vào tùy chọn, nội dung thông báo hoặc nhật ký VietAuto.

Nếu chờ lâu không thấy nút nhập mã: kiểm tra Wi-Fi, thông báo, quyền mạng cục bộ và việc cho VietAuto chạy nền; tắt/bật Gỡ lỗi không dây rồi bắt đầu tìm lại. Có thể dùng **Không tìm thấy? Nhập cổng thủ công** để quay về cách cũ.

Bản thử nghiệm 0.6.1 beta 1, versionCode 11, cùng khóa ký 0.5.0/0.6.0. Giữ tính năng màn đen OLED và ADB cho mở app, cấp quyền, âm thanh của 0.6.0. Chưa xác minh thao tác thông báo/mDNS trên S24 Ultra One UI 9 và VF6 thực tế. Kiểm thử JVM không xác nhận thay cho thử nghiệm trên máy.
