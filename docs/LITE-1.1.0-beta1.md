# VietAuto Lite 1.1.0 Beta 1

## Xem TubeHaus khi xe đỗ

1. Cài [TubeHaus cho Android](https://biolend83.github.io/tubehaus/) trên điện thoại. Bản được đối chiếu mã gói là 3.1.0.
2. Mở VietAuto → Trang chủ → **Lite**. Chọn **Cho phép chiếu màn hình**. Nếu Android hỏi, chọn toàn bộ màn hình. Thông báo và nội dung riêng tư có thể xuất hiện trên xe.
3. Bật dịch vụ Trợ năng VietAuto. Dịch vụ nhận biết ứng dụng phía trước và chuyển thao tác chạm từ xe về điện thoại. Cấp quyền micro nếu cần thu âm thanh phát lại.
4. Kết nối xe bằng USB hoặc không dây. Giữ điện thoại mở khóa. Chạm **TubeHaus** trên màn hình xe. Nếu Android chặn mở từ nền, mở TubeHaus trên điện thoại.
5. Khi xong, dừng chia sẻ màn hình từ thông báo hệ thống. Android có thể yêu cầu cấp lại quyền ở phiên sau.

Nếu hình dừng, kiểm tra điện thoại còn mở khóa, TubeHaus đang ở phía trước và xe đang đỗ. Nếu không có tiếng, kiểm tra quyền micro và chọn thu âm thanh tự động trong VietAuto. Android hoặc ứng dụng nguồn có thể hạn chế thu âm thanh. Một số thiết bị cần kết nối lại sau khi đổi phương thức âm thanh.

## Chọn chế độ

- **Full** giữ cách hoạt động cũ và là mặc định. Cấu hình chia ô và thông tin ghép đôi vẫn được giữ khi chuyển chế độ.
- **Lite** ngắt cầu nối ADB của VietAuto, dừng dò cổng và bỏ qua bước ghép đôi. Lite không thay đổi công tắc gỡ lỗi hệ thống của điện thoại.
- **Tự động** vẫn cho phép dò ADB. Khi cầu nối mở ứng dụng chưa sẵn sàng, VietAuto hiển thị Lite. Khi cầu nối hoạt động, ứng dụng chuyển sang Full. Để xem liên tục mà không tự chuyển, chọn Lite cố định.

## TubeHaus Web

Nếu có [máy chủ TubeHaus](https://github.com/biolend83/tubehaus), chọn **Máy chủ TubeHaus Web** trên thẻ Lite, nhập địa chỉ HTTPS mà điện thoại truy cập được rồi lưu. Chọn **TubeHaus Web** trên xe. Trang này dùng trình duyệt của VietAuto và không cần Trợ năng. Để trống địa chỉ rồi lưu để khôi phục trình duyệt thông thường. Chưa kiểm thử phát video trên máy chủ thật.

## Kiểm tra trên xe trước khi phát hành

- Tắt gỡ lỗi USB và Wi-Fi. Kết nối từng lần bằng cáp và không dây, xác nhận Lite không hỏi ghép đôi.
- Kiểm tra hình, âm thanh, chạm, vuốt và xoay máy khi xe đỗ. Khóa máy, đổi ứng dụng, thu hồi quyền và kiểm tra màn hình chờ.
- Dùng mô phỏng tín hiệu xe di chuyển để kiểm tra cả hai lối xem TubeHaus ngừng hiển thị.
- Kiểm tra mất và khôi phục ADB ở chế độ Tự động. Chuyển về Full và kiểm tra bố cục cũ.
