# Kết quả build VietAuto VF6 0.5.0

Ngày: 16/12/2026. Bản thanh dock tùy chỉnh, dựa trên main 0.4.4 (`359c66d`).

- **1.594 kiểm thử JVM / 223 lớp**, không thất bại, lỗi hay bỏ qua. Bao gồm 11 kiểm thử mới cho lưu kiểu dock, kéo qua vạch chia, chuyển nhóm, giới hạn danh sách, JSON không hợp lệ, vị trí nút nổi và sao lưu không tự cấp quyền.
- **6 trường hợp dựng giao diện Compose**: trang điện thoại, dock dưới, dock trái nền mờ, nút nổi, tự ẩn và giữ mở khi chỉnh khung. Đã xem ảnh để rà tương phản chữ và bố cục.
- Chuỗi 15 khung hình trong 7 giây xác nhận dock tự ẩn; khi giữ chế độ chỉnh thì dock còn hiển thị. Vùng ứng dụng luôn **1280 × 720** trong bài kiểm tra tự ẩn, không đổi kích thước theo timer.
- Debug build/test và signed release build: **BUILD SUCCESSFUL**. Release đã qua `lintVitalRelease`.
- APK release: `net.prototux.aare.vf6`, `versionCode=9`, `versionName=0.5.0-vf6`, nhãn `VietAuto VF6`; không bật debuggable. Min SDK 23, compile/target SDK 37; tài nguyên mặc định tiếng Việt và locale `vi`.
- Đã xác minh chữ ký APK 0.5.0 và đối chiếu APK 0.4.4 tải từ GitHub: cùng chứng chỉ SHA-256 `8b04cadaeeb2205fc541153f6c62010d5aadb1bb979d1ab6f8363a053d1bcdc1`, cho phép cài đè giữ dữ liệu.
- Có đầy đủ **1.541 mục tài nguyên tiếng Việt**. Cấu hình dock được giữ trong sao lưu cài đặt; nhập tệp không cấp quyền Shizuku/ứng dụng.

APK: [Tải VietAuto 0.5.0](https://github.com/vietho88/Vietauto/releases/download/v0.5.0/VietAuto-VF6-0.5.0.apk).

SHA-256: `23a424675b715456b3334e03d329d76a3ff35a8b0b3c19514cc384a611c46dae`

Hướng dẫn và ảnh: [DOCK.md](DOCK.md). Các ô màu trong ảnh dựng là nội dung minh họa; ảnh không phải ảnh chụp trên xe.

Chưa kiểm thử cảm ứng, màn hình ảo Shizuku và độ trễ thực tế trên S24 Ultra / One UI 9 và VF6. Kiểm thử JVM và Layoutlib không thay thế thử nghiệm thiết bị. Các giới hạn riêng của Android/ứng dụng bên ngoài vẫn có thể áp dụng.

Báo cáo cục bộ: `VietAuto/app/build/reports/tests/testDebugUnitTest/index.html`, `docs/research/test-summary-0.5.0.json`, `docs/research/dock-render.log`, `docs/research/dock-motion.log`, `docs/research/release-build-0.5.0.log`.
