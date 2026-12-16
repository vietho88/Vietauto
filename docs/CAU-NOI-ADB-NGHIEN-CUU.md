# Nghiên cứu cầu nối ADB cho VietAuto

Yêu cầu: ghép đôi ADB không dây trên điện thoại, sử dụng cầu nối của VietAuto làm chính cho các ô ứng dụng và quyền, giữ Shizuku làm lựa chọn dự phòng. Giao diện quyền thể hiện trạng thái thực tế như ảnh tham khảo.

## Kết quả khảo sát mã hiện tại

- `PrivilegedState` xác định khả năng chạy ứng dụng, âm thanh, micro và cấp quyền từ Shizuku/root. Các màn hình và dịch vụ dùng trực tiếp các cổng khả năng này; đổi tên mục Shizuku trên giao diện không thay được backend.
- `RootHandover` đã có cơ chế bàn giao Binder bằng broadcast hướng đích và token dùng một lần qua stdin. Các entry point như `LaunchMain` đã dùng giao thức đó. Một transport ADB cần duy trì luồng shell hai chiều, cấp token qua stdin, xác minh Binder và kết thúc tiến trình khi luồng đóng; không đưa token lên dòng lệnh.
- `DebugAutomation` có thể chủ động tắt gỡ lỗi sau khi rời xe. Trạng thái cầu nối cần cập nhật khi việc này làm mất phiên ADB và không tự báo đang chạy sau khi mất kết nối.
- Các tính năng audio, launcher, Wi-Fi, Bluetooth và cấp quyền hiện có helper/gate riêng; phải kiểm thử từng đường đi ADB, không suy ra chúng hoạt động chỉ từ việc ghép đôi thành công.

## Âm thanh qua cùng cầu nối

Âm thanh cũng phải dùng cầu nối ADB tích hợp của VietAuto, không yêu cầu một ứng dụng ADB khác. `SuAudioMain` đã tạo `ShellAudioService` dưới UID shell, cấp Binder qua `RootHandover` và giữ helper sống nhờ stdin; có thể tái sử dụng entry point này bằng một transport ADB thực sự có luồng hai chiều, sau khi xác minh thư viện ADB hỗ trợ đóng/thoát shell và chuyển Binder đúng. Không gắn trạng thái âm thanh vào kết quả ghép đôi: chỉ báo đang dùng ADB sau khi helper xác thực, mở được audio policy và bắt đầu thu thành công.

`CaptureOrder` hiện chọn system/root/Shizuku/ghi màn hình; cần thêm phương thức ADB riêng, ưu tiên ADB, xử lý thất bại và chết Binder cho cả kênh nhạc lẫn chỉ đường, sau đó dự phòng Shizuku rồi ghi màn hình nếu người dùng đã cấp. Kiểm tra riêng cơ chế âm lượng, tắt tiếng loa điện thoại và tách/trộn chỉ đường; không giả định mọi máy/xe hỗ trợ. Trang âm thanh phải cho thấy phương thức đang chạy thực tế thay vì chỉ phương thức đã ghép đôi.

Mã tham khảo ADB Shell Tool đã được tải về vùng `.toolchain/adb-reference` để khảo sát, chưa tích hợp. Ví dụ dùng `libadb-android` qua JitPack và lớp certificate nội bộ của Android; cần xác minh nguồn phụ thuộc, tương thích One UI và lưu khóa trước khi sử dụng. Máy phát triển hiện không có thiết bị Android nào được ADB nhận, nên chưa thể xác minh ghép đôi, Binder hoặc âm thanh trên điện thoại.

## Nguồn công khai tham khảo

- [Kiến trúc ADB Wi-Fi của Android](https://android.googleid.googlesource.com/platform/packages/modules/adb/+/cfd2bdab2566dc69dea807f9c9690e19d9808a06/docs/dev/adb_wifi.md): cổng ghép đôi và cổng kết nối là hai dịch vụ riêng.
- [ADB Shell Tool](https://github.com/pabloajoinglez/AdbShellTool): ví dụ ghép đôi và kết nối ADB nội bộ, dùng SPAKE2, TLS và mDNS; cần đánh giá phiên bản thư viện, giấy phép và an toàn trước khi đưa vào sản phẩm.

## Công việc cần hoàn thiện trước khi thay Shizuku

1. Chọn và kiểm tra thư viện ghép đôi/tls, nguồn và giấy phép; khóa xác thực lưu riêng trên điện thoại và không đưa vào sao lưu.
2. Hướng dẫn bật gỡ lỗi không dây; nhập mã ghép đôi rõ ràng do người dùng chủ động cung cấp; phân biệt đã ghép đôi, kết nối và helper sẵn sàng. Không lưu/log mã sáu số.
3. Xây transport ADB khởi chạy từng helper hiện có; kiểm tra UID `shell`, định danh Binder và vòng đời qua mất kết nối. Không mở giao diện chạy lệnh shell tùy ý.
4. Cập nhật các gate launcher/âm thanh/micro/cấp quyền để chỉ hiện sẵn sàng khi đường đi tương ứng chạy thật; kiểm thử dự phòng Shizuku, dừng tiến trình và va chạm khi hai cầu nối cùng hoạt động.
5. Trang Quyền đọc trạng thái thực và cho phép khôi phục từng cài đặt. Không tự vô hiệu hóa Android Auto hoặc xóa quyền người dùng đã cấp mà không có thao tác rõ ràng.
6. Kiểm thử trên S24 Ultra và VF6, gồm bật/tắt Wi-Fi debugging, đổi mạng, khởi động lại, khóa màn hình, rời xe, khởi chạy lại cầu nối và các tổ hợp ứng dụng. Android/One UI có thể yêu cầu người dùng thao tác lại sau khi khởi động.

**Trạng thái:** nghiên cứu, chưa có cầu nối ADB tích hợp hay APK phát hành cho tính năng này.
