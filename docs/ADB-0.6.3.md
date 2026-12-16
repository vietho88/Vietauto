# VietAuto 0.6.3 beta 1

Bản thử dành cho điện thoại Android 12 trở lên dùng gỡ lỗi không dây. VietAuto ưu tiên ADB cho việc mở ứng dụng, âm thanh, micro xe, cấp quyền và hỗ trợ ghép nối Bluetooth, Wi-Fi xe. Nếu cách thu âm tách kênh thất bại, ứng dụng có thể thử thu âm trộn qua ADB. Shizuku vẫn là lựa chọn dự phòng.

## Cách thử khi xe đang đỗ

1. Cài APK, dừng Shizuku và mở VietAuto. Chỉ bật gỡ lỗi không dây trên mạng tin cậy.
2. Vào **Quyền và cầu nối ADB**. Nếu đã ghép đôi, chọn **Tìm và kết nối lại**. Nếu chưa, ghép bằng mã 6 chữ số của điện thoại. Cổng ghép đôi và cổng kết nối khác nhau.
3. Đợi kết quả của năm dịch vụ. **Đã phản hồi** xác nhận tiến trình đã khởi chạy và trả lời qua Binder. Phép thử không tự cấp quyền, bật micro hay thay đổi kết nối xe.
4. Kết nối xe, thử mở bản đồ trong một ô, phát nhạc và nghe chỉ đường. Nếu có lỗi, gửi tên dòng không phản hồi và thao tác bị lỗi. Không gửi mã ghép đôi.

Sau khi khởi động lại hoặc đổi mạng, nếu điện thoại tắt gỡ lỗi không dây, cần bật lại và kết nối lại. Chưa xác nhận trên Galaxy S24 Ultra chạy One UI 9 và VinFast VF6. Bản thử không thay đổi kênh cập nhật ổn định.

## Tham khảo

VietAuto dùng [libadb-android](https://github.com/MuntashirAkon/libadb-android) để liên lạc với ADB trên điện thoại. Thiết kế tham khảo cách [LADB](https://github.com/tytydraco/LADB) kết nối cục bộ và cách [scrcpy](https://github.com/Genymobile/scrcpy/blob/master/doc/develop.md) khởi chạy tiến trình Android qua ADB.
