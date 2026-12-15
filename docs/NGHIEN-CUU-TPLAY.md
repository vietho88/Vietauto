# Nghiên cứu TPlay và hướng triển khai VietAuto VF6

Ngày đối chiếu: 15/12/2026. Yêu cầu đã xác nhận: VinFast VF6, Samsung S24 Ultra / One UI 9, điện thoại kết nối qua Android Auto USB/Wi-Fi, chia màn hình và chọn ứng dụng trong điện thoại; có thể dùng Shizuku, chưa root. Người dùng chưa cung cấp số phiên bản Android hoặc bản firmware VF6.

## TPlay thực hiện những gì?

[Website TPlay](https://tplay.io.vn/) giới thiệu hai sản phẩm. Auto hướng tới đưa ứng dụng điện thoại lên xe, bố cục 1–4 ô, nhiều bảng lái, hình nền và điều khiển giọng nói. Lite tập trung vào dashboard, YouTube/VTV Go và điều khiển xe không cảm ứng. Đây là thông tin nhà phát triển quảng bá, chưa phải kết quả kiểm thử của dự án này.

Ảnh cấu hình bố cục cho thấy 12 kiểu: một ô; hai ô ngang/dọc; ba cột/hàng; một ô lớn trái/phải/trên/dưới kèm hai ô nhỏ; bốn cột/hàng; lưới 2×2. Ảnh dashboard VIP 3 cho thấy ba thẻ bo góc trên nền ảnh, thẻ xe/tốc độ, video, bản đồ và dock phía dưới.

[Kho GitHub TPlay được website liên kết](https://github.com/shinchii/tplay) tại thời điểm khảo sát hiển thị website, ảnh và tệp cập nhật; chưa thấy dự án Android có thể build. Không xác định được kiến trúc nội bộ của TPlay từ landing page. Không sử dụng APK, tài khoản, API riêng hoặc đồ họa của TPlay trong ứng dụng mới. Ảnh tham chiếu và HTML chỉ được lưu trong `docs/research` phục vụ đối chiếu.

## Các dự án GitHub đã đối chiếu

| Dự án | Vai trò có ích | Đánh giá cho yêu cầu VF6 |
| --- | --- | --- |
| [AARE](https://github.com/prototux/AARE) · GPL-3.0 | Phía điện thoại của giao thức Android Auto, USB/Wi-Fi, video, cảm ứng và mở app qua Shizuku | Chọn làm nền tảng thử nghiệm. Có mã nguồn truyền hình ảnh thật, không chỉ giao diện mẫu. |
| [Fermata](https://github.com/AndreyPavlenko/Fermata) · GPL-3.0 | Trình phát nhạc/video/IPTV và tích hợp Android Auto | Phù hợp giải trí, chưa trực tiếp giải quyết không gian nhiều app bất kỳ. |
| [Dextop](https://github.com/NarYuki/Dextop) · GPL-3.0 | Màn hình ảo, workspace và nhiều cửa sổ | Tham khảo cách chia và lưu workspace; cơ chế desktop phụ thuộc khá nhiều OEM, đặc biệt DeX. Không nhập mã Dextop vào bản này. |
| [Android car-samples](https://github.com/android/car-samples) · Apache-2.0 | Bộ mẫu chính thức cho Android Auto/AAOS | Tham khảo vòng đời và tích hợp xe; template thông thường không phải nơi chứa tùy ý giao diện ứng dụng điện thoại. |
| [AndroidX Media3](https://github.com/androidx/media) · Apache-2.0 | Trình phát và media session | Là thành phần giải trí được nền tảng sử dụng, không thay thế lớp kết nối xe. |

[Tài liệu Apps của AARE](https://github.com/prototux/AARE/wiki/Apps) mô tả mở app thông thường bằng root/Shizuku. Chạy giao diện điện thoại của Maps khác với host giao diện Android Auto riêng của Maps. Bản VF6 ưu tiên cách mở giao diện điện thoại trên từng màn hình ảo.

[Danh sách đầu xe thử nghiệm của AARE](https://github.com/prototux/AARE/wiki/Tested-head-units) chưa tìm thấy VinFast khi kiểm tra. Không coi việc hỗ trợ USB/Wi-Fi trong mã nguồn là bằng chứng đã chạy được trên VF6. Cần kiểm tra bắt tay, chứng chỉ, độ phân giải, mép màn hình, cảm ứng và âm thanh trên xe thật.

## Phần đã triển khai trong mã nguồn

- Nhập AARE tại commit `56ffb5228e74669c5a6aa51c421969c898c54571`, giữ giấy phép và tài liệu gốc.
- Thêm ứng dụng tích hợp **VF6 · Chia màn hình**, tự mở khi khởi tạo giao diện xe.
- Chọn 1–4 ô và 12 kiểu bố cục như nhóm chức năng trong ảnh TPlay; tỷ lệ 50/50, 60/40, 70/30 cho hai ô và nhóm một ô lớn.
- Chọn app có biểu tượng launcher trong điện thoại; chọn cùng app ở ô khác sẽ đổi chỗ, tránh chạy trùng trong cùng workspace.
- Mỗi app có surface và helper Shizuku riêng; dùng cơ chế mở app, đổi kích thước và chuyển cảm ứng có sẵn của AARE.
- Lưu số ô, kiểu chia, tỷ lệ và thứ tự app dưới dạng JSON; nhớ cả các ô tạm ẩn. Cho phép xuất/nhập qua cơ chế sao lưu cấu hình.
- Đổi app trên xe qua tiêu đề ô khi đỗ; các app trong danh sách đã cho phép trên điện thoại xuất hiện trong trình chọn.
- Thẻ xe VF6 tùy chọn: đồng hồ thật, hình xe vector tự vẽ, tốc độ xe/GPS còn mới trong 5 giây; thiếu dữ liệu hiển thị “—”.
- Bảng màu kính mờ mặc định, dock và ngày/đêm từ hệ thống theme nền tảng. Việt hóa luồng cấu hình chính; những trang nâng cao chưa dịch vẫn dùng tiếng Anh.
- ID cài đặt riêng `net.prototux.aare.vf6`. Tắt kiểm tra cập nhật bản gốc để không đề nghị thay fork bằng APK upstream.

## Phần còn cần xác minh hoặc phát triển tiếp

Kết nối VF6 và các app cụ thể chưa được kiểm thử trên thiết bị thực. Một số app từ chối màn hình phụ hoặc chặn nội dung hình ảnh/âm thanh. Không cam kết “mọi app” tương thích chỉ từ việc có biểu tượng trong danh sách. Bốn app đồng thời còn phụ thuộc RAM, GPU, nhiệt độ điện thoại và kích thước hiển thị mà VF6 cấp cho Android Auto.

Giọng nói sử dụng trợ lý điện thoại theo khả năng nền tảng, chưa có trợ lý tiếng Việt chuyên biệt như quảng bá của TPlay. Chưa triển khai kho xe 3D, tách nền AI, đăng ký thuê bao, thanh toán hay OTA riêng. Những tính năng này cần dịch vụ hoặc tài sản riêng, ngoài ưu tiên chia màn hình đã được người dùng xác nhận.

## Trình tự thử nghiệm trên VF6

1. Xác định model điện thoại và Android/One UI. Khởi động Shizuku và cho phép VietAuto.
2. Thử giao diện xem trước trên điện thoại, bố cục hai ô trước; xác nhận mỗi app mở được trên màn hình ảo.
3. Thử USB trên VF6 đang đỗ. Ghi nhận kết quả nhận thiết bị, bắt tay, chứng chỉ và độ phân giải. Chỉ làm bước chứng chỉ nếu giao diện kết nối báo cần thiết.
4. Kiểm tra chạm bốn góc, nút Back, chuyển app, từng tỷ lệ và chọn lại app đã có trong ô khác.
5. Kiểm tra âm thanh qua phần cấu hình Car audio, ngắt/kết nối lại cáp, tắt/bật màn hình điện thoại, xoay màn hình và Shizuku khởi động lại.
6. Sau khi USB ổn mới thử Wi-Fi, ba/bốn ô, và phiên chạy dài. Lưu log để xử lý khác biệt riêng của VF6.

Hướng dẫn cài đặt và trạng thái build nằm ở [README dự án](../VietAuto/README-VI.md). Các giới hạn hiển thị khi xe di chuyển tiếp tục theo quy tắc có sẵn của nền tảng; bố cục không tự biến app video thành app dẫn đường.

## Bổ sung theo yêu cầu trong bản 0.2.0

Đã thêm tay kéo cho mọi nhóm chia ngang/dọc, kích thước tự lưu theo bố cục, picker app có tìm kiếm đọc trực tiếp app trong máy và preview điện thoại tương tác. Nguồn cập nhật mới chỉ tới `vietho88/Vietauto`, thay cho việc giữ tắt updater của bản nền tảng. Đã thêm kiểm tra APK, trình tải và nút mở trình cài đặt, cùng workflow phát hành trong `.github/workflows/publish-vietauto.yml`.

Ba chính sách gỡ lỗi được triển khai bằng quyền `WRITE_SECURE_SETTINGS` cấp có chủ đích qua Shizuku. Trạng thái thật của ADB và Shizuku được hiển thị riêng. Theo [tài liệu Shizuku](https://shizuku.rikka.app/guide/setup/), khởi động lại máy chưa root cần khởi động lại Shizuku; việc bật ADB ở boot không thay thế bước đó. Không lấy quảng cáo “app ngân hàng vẫn chạy” trong ảnh làm cam kết tương thích. Chi tiết vận hành và giới hạn nằm trong README tiếng Việt.
