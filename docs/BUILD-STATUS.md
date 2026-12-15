# Kết quả build VietAuto VF6 0.2.0

Ngày: 15/12/2026. Máy mục tiêu: Samsung S24 Ultra / One UI 9 và VinFast VF6.

- Gradle: **BUILD SUCCESSFUL** từ mã nguồn cuối cùng.
- **1.534 kiểm thử / 211 suite, 0 thất bại, 0 lỗi, 0 bỏ qua.** Có kiểm thử mới cho kéo đường chia, lưu các nhóm lồng nhau, reset/preset, cấu hình Release, tệp tải thiếu/thừa/sai hash, package/phiên bản/khóa ký và chính sách đếm ngược rời xe.
- APK đúng package `net.prototux.aare.vf6`, `versionCode=2`, `versionName=0.2.0-vf6`; min SDK 23, target/compile SDK 37.
- APK 0.1.0 và 0.2.0 đều được xác minh chữ ký, cùng chứng chỉ SHA-256 `8b04cadaeeb2205fc541153f6c62010d5aadb1bb979d1ab6f8363a053d1bcdc1`, cho phép cài đè giữ dữ liệu.
- Workflow GitHub đã được đọc/parse YAML và kiểm tra cấu trúc repo/khóa ký/các bước build và phát hành. Chưa thực thi trên GitHub.

APK: [VietAuto-VF6-0.2.0-debug.apk](../dist/VietAuto-VF6-0.2.0-debug.apk).

SHA-256 của APK:

```text
fb8434789a3a6c283fc97770282089e033aecfbe5524f78340144b36836d14ac
```

Mã nguồn: [VietAuto-VF6-0.2.0-source.zip](../dist/VietAuto-VF6-0.2.0-source.zip).

Nguồn cập nhật là repo công khai vietho88/Vietauto và các tệp APK được phát hành qua GitHub Releases. Keystore không được đưa vào repo hoặc Release. Chưa kiểm thử toàn trình tải/cài bản mới từ điện thoại vì không có thiết bị Android kết nối trong phiên phát triển.

Chưa chạy giao diện/cảm ứng/Shizuku, countdown nền, thay đổi cài đặt hệ thống hay khởi động lại trên S24 Ultra / One UI 9, cũng chưa thử USB/Wi-Fi trên VF6. Unit test và chữ ký APK không thay thế kiểm thử các phần này trên máy thật. Đặc biệt, ẩn mục nhà phát triển không đảm bảo tương thích app ngân hàng; tự bật ADB không tự khởi động Shizuku.

Hướng dẫn: [README-VI.md](../VietAuto/README-VI.md), [GitHub update](GITHUB-UPDATE.md). Báo cáo JUnit tại `VietAuto/app/build/reports/tests/testDebugUnitTest/index.html`, số liệu tổng hợp tại `docs/research/test-summary-0.2.0.json`.
