# Kết quả build VietAuto VF6 0.3.0

Ngày: 15/12/2026. Máy mục tiêu: Samsung S24 Ultra / One UI 9 và VinFast VF6.

- Gradle: **BUILD SUCCESSFUL** từ mã nguồn đóng gói.
- **1,539 kiểm thử / 213 suite, 0 thất bại, 0 lỗi, 0 bỏ qua.** Bao gồm kiểm tra đọc nguồn cập nhật tĩnh, dự phòng khi mất mạng/JSON sai/thiếu hash/nguồn APK sai, lỗi tiếng Việt và độ đầy đủ tài nguyên.
- Đối chiếu **1,411 mục tài nguyên**: tiếng Việt đầy đủ và giữ nguyên tham số định dạng so với bản trước; không còn tên hiển thị AARE. APK chỉ chứa mặc định tiếng Việt và locale `vi`.
- Cấu hình Hành khách theo yêu cầu được áp dụng một lần khi nâng cấp/cài mới, có thông báo trên trang chủ và công tắc tắt lại. Bộ kiểm thử gồm chính sách hiển thị mọi ứng dụng ở chế độ Hành khách; thay đổi tốc độ xe không làm thay đổi chế độ này. Chưa xác minh trên thiết bị thật.
- APK: `net.prototux.aare.vf6`, `versionCode=3`, `versionName=0.3.0-vf6`; min SDK 23, target/compile SDK 37. Nhãn: `VietAuto VF6`.
- Đã xác minh chữ ký APK, cùng chứng chỉ với bản 0.2.0: `8b04cadaeeb2205fc541153f6c62010d5aadb1bb979d1ab6f8363a053d1bcdc1`.
- Workflow phát hành đã được parse YAML và cập nhật tạo/đính kèm/đẩy `update.json`. Chưa thực thi trên GitHub; các secret ký APK vẫn cần cấu hình nếu muốn chạy Actions.

APK: [Tải VietAuto 0.3.0](https://github.com/vietho88/Vietauto/releases/download/v0.3.0/VietAuto-VF6-0.3.0.apk).

SHA-256: `48a7967ffee2954f11a0255bef2c249a5f6e767aad2b332ec0bd22691c76e8d3`

Nguồn cập nhật là tệp `update.json` công khai trên nhánh main, dự phòng bằng tệp cùng tên đính kèm Release. Bộ cập nhật không gọi REST API và không chứa token GitHub. APK kiểm tra dung lượng, SHA-256, mã ứng dụng, phiên bản và khóa ký trước khi mở trình cài đặt.

Bản 0.2.0 vẫn có lỗi bộ cập nhật cũ: cần tải/cài đè APK 0.3.0 một lần, không gỡ app. Giữ cùng khóa ký và mã ứng dụng để giữ cài đặt.

Chưa chạy giao diện/cảm ứng/Shizuku, chính sách gỡ lỗi nền hoặc USB/Wi-Fi trên S24 Ultra / One UI 9 và VF6 thực tế. Kiểm thử JVM và xác minh APK không thay thế thử nghiệm trên thiết bị. Các ứng dụng khác và thông báo do Android cung cấp dùng ngôn ngữ của chính chúng.

Báo cáo cục bộ: `VietAuto/app/build/reports/tests/testDebugUnitTest/index.html`, `docs/research/test-summary-0.3.0.json`.
