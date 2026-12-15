# Kết quả build VietAuto VF6 0.1.0

Ngày: 15/12/2026. Thiết bị mục tiêu: VinFast VF6 và Samsung S24 Ultra / One UI 9, dùng Shizuku.

## Đã xác minh

- `scripts/build.ps1`: Gradle báo **BUILD SUCCESSFUL**, tạo APK debug.
- **1.519 kiểm thử trong 208 suite: 0 lỗi, 0 thất bại, 0 bỏ qua.** Sáu kiểm thử workspace đều qua, gồm khôi phục cấu hình, dữ liệu hỏng, chọn trùng/đổi chỗ, giữ ô tạm ẩn và tính đầy đủ của 12 bố cục.
- `apksigner verify --verbose`: chữ ký APK hợp lệ, xác minh được v1 và v2.
- `aapt dump badging`: nhãn `VietAuto VF6`, package `net.prototux.aare.vf6`, version `0.1.0-vf6`, min SDK 23, target/compile SDK 37.
- JDK 21, Android SDK 37.0; các công cụ build nằm cục bộ trong `.toolchain`.

APK: [VietAuto-VF6-0.1.0-debug.apk](../dist/VietAuto-VF6-0.1.0-debug.apk).

SHA-256:

```text
8e8e6210fcb3a7cf43bbdac8b798ccbf4d398b8835801dfb56d558199fb56503
```

Mã nguồn tương ứng: [VietAuto-VF6-0.1.0-source.zip](../dist/VietAuto-VF6-0.1.0-source.zip). Giấy phép GPL-3.0 và các thông báo của nền tảng được giữ trong mã nguồn.

## Phạm vi kiểm chứng

Đã biên dịch mã Android và chạy kiểm thử JVM trên Windows. Không có kết quả cài/chạy trên điện thoại, emulator hoặc xe thật trong phiên này. Các test không thay thế được thử nghiệm Shizuku, hiển thị nhiều app, tương tác cảm ứng, âm thanh, bắt tay/chứng chỉ, USB/Wi-Fi và kết nối lại trên VF6.

Lần chạy đầu phát hiện thiếu các lệnh POSIX trên Windows. Script build đã thêm Git for Windows vào PATH cho tiến trình hiện tại và tắt việc MSYS tự mở rộng ký tự `*`. Test quoting gốc được đổi từ truyền câu lệnh bằng `sh -c` sang stdin, giữ nguyên dữ liệu và assertions để kiểm tra đúng POSIX quoting mà không bị lớp xử lý dấu nháy của Windows xen vào. Không bỏ test để đạt kết quả trên.

Hướng dẫn thử thiết bị thực: [README-VI.md](../VietAuto/README-VI.md). Báo cáo JUnit HTML tại `VietAuto/app/build/reports/tests/testDebugUnitTest/index.html`; số liệu tổng hợp tại `docs/research/test-summary.json`.
