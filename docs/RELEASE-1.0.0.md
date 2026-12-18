# VietAuto 1.0.0

Trung tâm chẩn đoán mới nằm ngay trên Trang chủ và trong Cài đặt.

## Kiểm tra và xử lý lỗi

- Xem trạng thái cầu nối ADB và kết quả xác minh riêng cho mở ứng dụng, âm thanh.
- Kiểm tra phiên chiếu, thu âm, quyền ứng dụng, truy cập thông báo, lớp phủ OLED và giới hạn pin.
- Mỗi mục có hướng dẫn và nút mở thiết lập phù hợp.
- Trạng thái cập nhật mỗi 3 giây khi trang đang mở. Dừng kiểm tra khi rời trang hoặc ứng dụng chạy nền.
- Xem báo cáo tổng hợp trước khi chia sẻ. Báo cáo giữ nguyên nội dung đã xem, gồm trạng thái và nhật ký sự cố có giới hạn.
- Nhật ký kết nối, ghi sự cố và nhật ký nâng cao được gom tại trung tâm chẩn đoán.

Kết nối ADB thành công chưa xác nhận dịch vụ mở app và âm thanh hoạt động. Chưa có kết quả kiểm tra được ghi là chưa xác minh. Không kết nối xe được hiển thị là trạng thái chờ. Trạng thái thu âm chưa xác nhận loa xe đã phát tiếng.

## Giao diện và độ ổn định

- Thẻ chẩn đoán bo tròn, hiển thị trạng thái bằng chữ và màu, cùng phong cách giao diện hiện tại.
- Có lối mở trung tâm chẩn đoán ngay từ Trang chủ.
- Xuất tệp nhật ký kết nối trên luồng nền, báo rõ nếu nơi lưu không mở được. Bộ lọc dữ liệu cá nhân hiện có được áp dụng khi xuất và sao chép.
- Ngăn khởi tạo đồng thời nhiều bộ ghi nhật ký sự cố.
- Giữ nguyên mã ứng dụng và khóa ký để cài đè, giữ cấu hình.

## Rà soát tương thích và giao diện

- Bổ sung điều kiện phiên bản Android trước các API về audio focus, thu âm, khởi chạy ứng dụng trên màn hình phụ, gỡ lỗi và thông báo.
- Bổ sung thư viện tương thích Java cho các API dùng trên Android cũ. Giữ mức Android tối thiểu hiện tại.
- Theo dõi phiên phát nhạc bằng trạng thái Compose để ảnh bìa cập nhật khi đổi ứng dụng nhạc.
- Đọc chuỗi và locale theo cấu hình Compose. Sửa khởi tạo quyền trả về Unit trong remember.
- Kiểm tra quyền trước khi đọc tên Bluetooth. Bỏ cách đọc địa chỉ MAC qua API dành riêng cho ứng dụng hệ thống.
- Thay cơ chế chờ kết quả kết nối bằng bộ chờ tương thích Android 6, có timeout và chỉ chấp nhận kết quả đầu tiên. Kiểm thử thêm hoàn tất từ luồng khác, timeout và lỗi kết nối.
- Khai báo rõ các API thử nghiệm tại phần tích hợp AndroidX.
- Hai phần triển khai host sử dụng giao diện nội bộ AndroidX có chú thích và ngoại lệ RestrictedApi tại đúng tệp. Không tắt kiểm tra tĩnh toàn dự án và không tạo baseline để bỏ qua lỗi.

Cơ chế tương thích Java dựa trên [hướng dẫn Android Developers](https://developer.android.com/studio/write/java8-support) và [desugar_jdk_libs 2.1.5](https://github.com/google/desugar_jdk_libs/blob/master/CHANGELOG.md).

## Rà soát thành phần

Đã bỏ nhánh điều hướng dữ liệu ô tô và nhà thông minh cũ, màn cấu hình nhà thông minh không còn được gọi, trình xem dữ liệu xe bị ẩn và hàm giao diện liên quan không còn dùng. Bỏ các mục nhật ký trùng vị trí trong cài đặt nâng cao.

Giữ lại phần xử lý dữ liệu xe dùng cho tốc độ trên Dashboard và các thành phần đọc cấu hình cũ. Thư viện ADB, âm thanh, phát nhạc và Shizuku dự phòng vẫn có nơi sử dụng nên được giữ lại. Không thay mã định danh ứng dụng để tránh làm mất đường cập nhật.

## Cập nhật và kiểm tra thực tế

Ngắt phiên chiếu trước khi cập nhật. Mở Cài đặt → Cập nhật VietAuto → Kiểm tra cập nhật, hoặc cài APK cùng chữ ký. Không cần gỡ bản cũ.

Bản này cần kiểm tra tiếp trên S24 Ultra và VF6. Kiểm thử tự động không thay thế thử kết nối USB, chuyển mạng xe, khóa điện thoại, âm thanh và OLED trên thiết bị thật.

## Kết quả kiểm tra bản phát hành

- 1.642 kiểm thử đạt, không có kiểm thử lỗi hoặc bị bỏ qua.
- Dựng APK release và lintRelease thành công.
- Kiểm tra tĩnh còn 475 cảnh báo và 16 gợi ý, không còn lỗi Error hoặc Fatal. Cảnh báo vẫn là phần cần tiếp tục rà soát, không được hiểu là mọi vấn đề đã hết.
- Bản này chưa được kiểm thử trực tiếp trên S24 Ultra và VF6.
