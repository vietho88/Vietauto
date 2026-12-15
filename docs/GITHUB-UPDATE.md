# Cập nhật VietAuto qua vietho88/Vietauto

Nguồn đã cấu hình: [vietho88/Vietauto](https://github.com/vietho88/Vietauto). API: `https://api.github.com/repos/vietho88/Vietauto/releases/latest`. Mã nguồn và workflow nằm trong repo; APK và gói mã nguồn được phân phối qua [GitHub Releases](https://github.com/vietho88/Vietauto/releases).

## Trong ứng dụng

Trang chủ có **Cập nhật VietAuto**. Mở mục này để kiểm tra, xem ghi chú, tải APK có tiến độ và cài bằng trình cài đặt Android. Tự kiểm tra hoạt động tối đa mỗi 6 giờ, khi không kết nối xe; cũng có nút kiểm tra thủ công. Tắt công tắc chỉ tắt kiểm tra tự động.

App chỉ đọc Release công khai của repo trên, không chứa GitHub token. APK phải mang tên có `VietAuto` và đuôi `.apk`, có đúng một APK phổ dụng trong mỗi Release. App kiểm tra dung lượng, SHA-256 khi GitHub cung cấp digest, package ID, versionCode cao hơn và cùng chứng chỉ ký với app đang cài. Android sẽ yêu cầu người dùng cho phép cài bản cập nhật; app không cài âm thầm.

Không cần `update.json`: dùng trực tiếp GitHub Releases, theo [API Releases của GitHub](https://docs.github.com/en/rest/releases/releases#get-the-latest-release). Tệp APK dùng URI cấp quyền đọc qua [Android FileProvider](https://developer.android.com/reference/androidx/core/content/FileProvider).

## Phát hành thủ công

Tạo Release có tag dạng `v0.3.0`, ghi chú phát hành và đính kèm đúng một APK, ví dụ `VietAuto-VF6-0.3.0.apk`. APK phải có `versionName=0.3.0-vf6`, `versionCode` lớn hơn bản cài (bản 0.2.0 dùng code 2), cùng package `net.prototux.aare.vf6` và cùng khóa ký. Chọn Release chính thức, không đánh dấu draft/prerelease. Khi có Release mới, app có thể tải và cài từ màn hình cập nhật.

## Phát hành bằng GitHub Actions

Đã chuẩn bị `.github/workflows/publish-vietauto.yml` ở gốc workspace. Đưa cấu trúc dự án gồm thư mục `VietAuto/` và `.github/` lên repo. Workflow chỉ chạy khi bạn chọn **Actions → Publish VietAuto APK → Run workflow**. Workflow chạy test, build APK đã ký rồi tạo Release với APK và checksum.

Trước lượt chạy đầu, tạo bốn repository secrets:

| Secret | Giá trị |
| --- | --- |
| `VIETAUTO_KEYSTORE_BASE64` | Base64 của đúng keystore đang ký bản cài |
| `VIETAUTO_KEYSTORE_PASSWORD` | Mật khẩu keystore |
| `VIETAUTO_KEY_ALIAS` | Alias khóa ký |
| `VIETAUTO_KEY_PASSWORD` | Mật khẩu của khóa |

Các APK thử nghiệm đã tạo trong workspace dùng `.toolchain/android-user/debug.keystore`, alias `androiddebugkey`, mật khẩu tiêu chuẩn `android`. Để cập nhật cài đè từ các APK này, dùng chính keystore đó trong workflow. Không đưa keystore vào repo hoặc gói mã nguồn. File này được giữ cục bộ; không đăng kèm Release. Workflow cần được cấu hình các secrets trên trước khi sử dụng để ký bản tiếp theo.

Có thể sao chép Base64 vào clipboard để điền secret, không ghi vào mã nguồn:

```powershell
$keystoreFile = Join-Path (Get-Location) '.toolchain\android-user\debug.keystore'
[Convert]::ToBase64String([IO.File]::ReadAllBytes($keystoreFile)) | Set-Clipboard
```

Nếu muốn chuyển sang khóa ký khác, các APK đã cài sẽ không nhận cập nhật cài đè qua cơ chế này. Giữ nguyên khóa cho toàn bộ chuỗi cập nhật.
