# VietAuto 0.6.8 beta 1

Thử duy trì hình của từng ô khi điện thoại tắt màn hình hoặc chuyển sang Doze. Có thể cài đè 0.6.6 và 0.6.7 beta 1. Chưa xác nhận trên One UI 9 và VF6 thực tế.

## Thay đổi

- Theo dõi trạng thái màn hình chính từ Android, kể cả khi kết nối xe lúc màn hình đã tắt. Tạm ngừng đo nếu xe chuyển sang giao diện riêng.
- Khi bật giữ thức, thử tạo màn hình có tiêu điểm riêng trên Android 14 trở lên. Nếu máy từ chối, dùng cấu hình cũ.
- Đọc mã nhóm thực tế của ô và điện thoại. Nếu ô đang ngủ và thuộc nhóm riêng đã xác minh, VietAuto mới thử yêu cầu Android đánh thức đúng màn hình đó. Không gửi phím nguồn, tự mở khóa hay yêu cầu quyền Trợ năng. Các API nội bộ có thể bị nhà sản xuất giới hạn.
- Báo cáo phân biệt khung hình từng ô với toàn bộ luồng hình xe. Không lưu ảnh màn hình. Số khung hình không cho biết nội dung có đen hay không.

## Nếu toàn bộ hình chiếu bị đen

Nếu xe có tiếng nhưng không thấy cả thanh dock, thử **Cài đặt → Nâng cao → Đặc điểm của ô tô → Gửi SPS/PPS một lần → Bật** rồi kết nối lại xe. Ghi nhớ lựa chọn cũ để khôi phục nếu không cải thiện. Khi chỉ một ô mất hình, giữ nguyên thiết lập SPS/PPS để kiểm tra ô đó trước.

## Cách kiểm tra khi xe đang đỗ

1. Kết nối ADB, vào **Cài đặt → Màn hình đen OLED**. Tắt lớp phủ AMOLED để thử khóa thật. Bật **Giữ từng màn hình ảo hoạt động** nếu đồng ý để nội dung tiếp tục hiện trên xe khi điện thoại khóa.
2. Ngắt và kết nối lại xe để áp dụng cấu hình mới. Mở bản đồ và một ô có hình thay đổi liên tục. Bấm nút nguồn, đợi ít nhất 10 giây. Quan sát từng ô và thanh dock.
3. Mở khóa rồi xem **Lần tắt màn hình gần nhất** trong mục trên. Dòng đầu cho biết trạng thái màn hình điện thoại và số khung đã mã hóa trong khoảng lấy mẫu. ACK là phản hồi giao thức từ xe, không xác nhận hình đã hiện đúng.
4. Nếu chỉ một ô mất hình, so sánh số khung mới của ô đó với toàn màn hình. Nội dung tĩnh có thể có 0 khung mới. Nhóm có dấu hỏi nghĩa là chưa đọc được thông tin. Khi cần hỗ trợ, chỉ gửi phần báo cáo đã che tên ứng dụng riêng tư.

Tham khảo [PowerManager của Android](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/os/PowerManager.java), [PowerManagerService](https://github.com/aosp-mirror/platform_frameworks_base/blob/master/services/core/java/com/android/server/power/PowerManagerService.java) và [cách scrcpy cấu hình màn hình riêng](https://github.com/Genymobile/scrcpy/blob/master/server/src/main/java/com/genymobile/scrcpy/video/NewDisplayCapture.java).
