# VietAuto VF6 · bản thử nghiệm 0.5.0

Ứng dụng cài trên **điện thoại Android**, kết nối cổng Android Auto của VF6. Nền tảng là [AARE](https://github.com/prototux/AARE), có thêm workspace chọn ứng dụng điện thoại và chia 1–4 ô theo hướng thiết kế TPlay. Giấy phép và nguồn gốc nằm trong [UPSTREAM.md](UPSTREAM.md) và [LICENSE](LICENSE).

Máy mục tiêu do người dùng xác nhận: **Samsung S24 Ultra / One UI 9**. Chưa có máy này kết nối trong phiên phát triển để xác minh hiển thị hoặc âm thanh.

## Cài đặt và sử dụng

1. Cài APK VietAuto VF6 lên điện thoại. Khởi động Shizuku và cho phép VietAuto sử dụng Shizuku trong mục Âm thanh/Car audio của ứng dụng.
2. Trên trang chủ, mở **Màn hình xe & ứng dụng**, bật **Mở ứng dụng điện thoại trên xe**. Chọn số ô, hình bố cục và app cho từng ô. Chọn trong hộp thoại tự thêm app vào danh sách cho phép. Các nhãn tiếng Việt hiển thị khi ngôn ngữ thiết bị là tiếng Việt; những mục nâng cao chưa dịch dùng tiếng Anh.
3. Có thể chọn thẻ **VF6 · Đồng hồ & tốc độ** thay cho một app. Ví dụ bố cục ba cột: thẻ VF6, trình phát, bản đồ. Không hiển thị tốc độ giả khi chưa có nguồn dữ liệu.
4. Xem trước giao diện xe trên điện thoại bằng chức năng Preview car screen có sẵn.
5. Khi xe đang đỗ, cắm cáp USB vào cổng Android Auto. Nếu Android hỏi ứng dụng xử lý kết nối, chọn VietAuto VF6. Giao diện sẽ mở vào **VF6 · Chia màn hình**. Nếu trở về dashboard, tìm chức năng này trong lưới ứng dụng.
6. Chạm tiêu đề, nút **Đổi app** hoặc cả ô trống để chọn ứng dụng ngay trên xe. Danh sách đọc các app có biểu tượng mở trong điện thoại, có tìm kiếm và icon; chọn app tự thêm vào danh sách cho phép. Dùng các nút 1–4 trên thanh tiêu đề để đổi số ô.
7. **Kéo thanh giữa các ô** ngang hoặc dọc rồi thả để đổi kích thước. Khung app được cập nhật khi thả, tránh phải tạo lại màn hình liên tục trong lúc kéo. Kích thước tự lưu riêng theo từng bố cục, kể cả các đường chia con của lưới 2×2. **Đặt lại khung** chỉ đặt lại bố cục đang dùng.
8. Trên điện thoại cũng có bản xem trước bố cục tương tác: chạm ô để chọn app, kéo các thanh chia để chỉnh kích thước. Các preset 50/50, 60/40, 70/30 vẫn có thể chọn lại.

Mỗi app hiển thị giao diện điện thoại trên màn hình phụ, có thể khác giao diện Android Auto chính thức của app đó. Nếu xe từ chối kết nối/chứng chỉ, giữ log trong Nâng cao để chẩn đoán. Chưa có kết quả thử trên VF6 thật, vì vậy APK là bản kiểm thử, chưa phải bản được xác nhận tương thích.

Giao diện và thông báo của VietAuto dùng tiếng Việt, không phụ thuộc ngôn ngữ điện thoại. Trang Giới thiệu đã được bỏ; thông tin giấy phép/nguồn gốc mã được giữ trong bộ mã nguồn.

Cấu hình 0.3.0 theo yêu cầu chủ repo bật sẵn **Chế độ hành khách** một lần khi nâng cấp hoặc cài mới. Với chế độ này, VietAuto không tự ẩn ứng dụng chỉ vì xe chuyển từ đỗ sang chạy; bộ chọn và kéo khung cũng tiếp tục có sẵn. Có thể tắt trong **Giao diện bảng lái → Chế độ hành khách**; lựa chọn tắt được giữ qua các lần mở app. Chỉ hành khách thao tác/xem video khi xe di chuyển. Giới hạn của Android, DRM hoặc ứng dụng bên ngoài vẫn có thể ảnh hưởng.

## Thanh dock tùy chỉnh 0.5.0

Mở **Cài đặt → Thanh dock** để đặt vị trí bốn cạnh, kích thước, nền, bo tròn, căn giữa và xem trước trực tiếp. Tự ẩn sau 5 giây hoặc dùng nút nổi kéo được. Giữ tay nắm để sắp xếp các mục và vạch chia; mũi tên chuyển nhóm, × xóa mục. Có thể thêm ứng dụng và tạo tổ hợp 1–4 ứng dụng với bố cục/tỷ lệ riêng.

Trên xe, nút **Chọn bố cục → Chỉnh khung** bật các đường chia có thể kéo; dấu ✓ kết thúc chỉnh. Dock tự nhớ lựa chọn, không khởi động lại ứng dụng khi tự ẩn/hiện. Hướng dẫn đầy đủ: [DOCK.md](../docs/DOCK.md).

## Có trong bản này

- 12 bố cục: một ô; hai ô ngang/dọc; ba cột/hàng; một ô lớn trái/phải/trên/dưới kèm hai ô nhỏ; bốn cột/hàng; lưới 2×2.
- Hai ô và bố cục một ô lớn có tỷ lệ 50/50, 60/40, 70/30.
- Kéo trực tiếp đường chia trên xe hoặc bản xem trước điện thoại, lưu kích thước từng bố cục.
- Chọn app theo từng ô, đổi chỗ khi chọn trùng, nhớ cấu hình qua lần mở tiếp theo và xuất/nhập cấu hình.
- Surface và helper Shizuku riêng cho từng app, chuyển cảm ứng và Back tới ô đang sử dụng.
- Bảng màu kính mờ/ngày/đêm, dock, hình nền và các tiện ích có sẵn của AARE.
- Cập nhật APK từ GitHub Releases của `vietho88/Vietauto`, có tiến độ tải và xác minh cùng khóa ký.
- Ba chính sách gỡ lỗi: hẹn tắt khi rời xe, ẩn mục nhà phát triển và bật lại gỡ lỗi USB sau khởi động.

## Ba tính năng gỡ lỗi trong ảnh tham chiếu

Mở **Gỡ lỗi & cầu nối** trên trang chủ. Cả ba công tắc mặc định tắt. Khởi động Shizuku, cho phép VietAuto sử dụng Shizuku, sau đó bấm **Cấp quyền qua Shizuku**. App chỉ bật công tắc khi thực sự có quyền `WRITE_SECURE_SETTINGS`; quyền này cho phép thay đổi cài đặt gỡ lỗi ngay cả khi Shizuku đã dừng.

**Tắt gỡ lỗi khi rời xe:** chọn thời gian 30/60/120/300 giây. Chỉ bắt đầu đếm sau một phiên kết nối xe thực sự bị ngắt; mở app khi đang ở nhà không tự tắt ADB. Kết nối lại hủy lịch. Có nút **Tắt ngay** trong lúc đếm; app không tắt khi phiên xe còn kết nối hoặc còn phụ kiện USB Android Auto. Tắt cả USB và gỡ lỗi Wi-Fi. Khi tiến trình bị hệ thống thu hồi, alarm dự phòng có thể chạy trễ theo giới hạn tiết kiệm pin của Android.

**Ẩn Tùy chọn nhà phát triển:** thay đổi trạng thái mục này trong Cài đặt. App kiểm tra lại USB/Wi-Fi ADB sau khi thay đổi; nếu One UI đồng thời tắt ADB, app cố khôi phục trạng thái cũ và báo không bật được chế độ ẩn. Không sửa hay giả kết quả đọc ADB của ứng dụng khác, không đảm bảo app ngân hàng chấp nhận.

**Tự bật gỡ lỗi khi khởi động lại:** sau `BOOT_COMPLETED` và lần mở khóa đầu tiên, app bật lại gỡ lỗi USB nếu quyền còn hiệu lực. Nếu đã chọn ẩn mục nhà phát triển, app áp dụng lại và kiểm tra tương tự. Đây là bật ADB, **không phải tự khởi động Shizuku**: [tài liệu chính thức Shizuku](https://shizuku.rikka.app/guide/setup/) mô tả việc cần khởi động lại cầu nối trên máy chưa root. Màn hình này hiển thị trạng thái USB, Wi-Fi ADB và Shizuku riêng, có nút **Bật gỡ lỗi USB** và **Mở Shizuku**.

Các chính sách và quyền gỡ lỗi là thiết lập của máy, không đưa vào tệp xuất cấu hình workspace. Chưa xác nhận các thao tác hệ thống này trên S24 Ultra / One UI 9 thực tế; khi hệ thống từ chối, app hiển thị lỗi thay vì báo thành công.

## Cập nhật ngay trong app

Cài đè APK 0.3.0 lên bản 0.2.0 một lần để sửa bộ cập nhật. Giữ nguyên app và dữ liệu, không gỡ cài đặt. Từ 0.3.0, app đọc update.json công khai và nguồn dự phòng từ Release, không gọi API GitHub Releases nên tránh lỗi hạn mức API theo IP. Sau đó mở **Cập nhật VietAuto** trên trang chủ. App kiểm tra Release mới, hiện ghi chú, tải APK và mở trình cài đặt Android. Chỉ nhận APK đúng package, versionCode cao hơn và cùng khóa ký; chưa có quyền cài APK thì có nút mở đúng trang cấp quyền của Android. Ngắt kết nối xe trước khi tải/cài.

Nguồn: [vietho88/Vietauto](https://github.com/vietho88/Vietauto). Tải APK từ [Releases](https://github.com/vietho88/Vietauto/releases); app chỉ thông báo khi phiên bản Release cao hơn phiên bản đang cài. Workflow phát hành và hướng dẫn cấu hình khóa ký nằm tại [GITHUB-UPDATE.md](../docs/GITHUB-UPDATE.md). Keystore không nằm trong repo hay các tệp Release.

## Giới hạn cần biết khi thử

Chưa thử kết nối VF6, cảm ứng và âm thanh trên thiết bị thật. Các app có nội dung được bảo vệ hoặc từ chối màn hình phụ có thể không hiển thị. Khởi đầu với hai ô để kiểm tra hiệu năng rồi tăng số ô. Sau khi khởi động lại điện thoại thường cần khởi động lại Shizuku theo cách thiết lập của bạn.

Âm thanh cần cấu hình riêng trong Car audio. Nếu app dừng khi điện thoại tắt màn hình, thử tùy chọn giữ điện thoại thức. Điều khiển giọng nói và núm xoay kế thừa nền tảng, chưa có xác nhận riêng cho VF6. Video theo chế độ sử dụng khi đỗ xe; bản này giữ quy tắc hiển thị khi di chuyển của nền tảng.

Với S24 Ultra / One UI 9, lượt thử đầu nên dùng USB, hai ô và bật giữ điện thoại thức nếu màn hình ảo bị đóng băng lúc máy tắt màn hình. Kiểm tra tiếp âm thanh, chạm bốn góc và nút Back rồi mới thử bốn ô/Wi-Fi. Không cần cài module Xposed cho luồng Shizuku này.

## Build từ mã nguồn

Dùng JDK 21 và Android SDK 37.0. Bộ test JVM gốc còn dùng `sh`, `echo`, `sleep`, `cat`; trên Windows có thể dùng các lệnh trong `Git/usr/bin` của Git for Windows (script build đã tự thêm đường dẫn này cho tiến trình hiện tại). Trong thư mục này:

```powershell
.\gradlew.bat --no-daemon :app:testDebugUnitTest :app:assembleDebug
```

APK mặc định: `app/build/outputs/apk/debug/app-debug.apk`. ID cài đặt: `net.prototux.aare.vf6`. Giữ namespace nguồn của AARE để cập nhật nền tảng thuận tiện. Bản gốc và fork có ID khác nhau; module Xposed của bản gốc chưa được điều chỉnh cho fork này.

Trong workspace đã có script `../scripts/build.ps1` sử dụng bộ công cụ đặt cục bộ trong `.toolchain`, không yêu cầu thay đổi Java toàn hệ thống. Báo cáo kiểm chứng được ghi sau khi quá trình build hoàn tất trong `../docs/BUILD-STATUS.md`.
