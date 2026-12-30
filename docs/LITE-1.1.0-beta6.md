# VietAuto Lite 1.1.0 Beta 6 · Âm thanh

Bản thử sửa cơ chế phục hồi khi nguồn thu âm thanh ném lỗi lúc khởi động hoặc đang đọc. Trước đây, hai trường hợp này có thể kết thúc luồng âm thanh mà không báo cho phiên xe khởi động lại hay thử phương thức khác. Bản này cũng kiểm tra nguồn phát lại đã thực sự bắt đầu ghi và giải phóng tài nguyên nếu Android từ chối.

Luồng cấp quyền âm thanh kiểm tra quyền Micro trước quyền chia sẻ màn hình. Trạng thái phương thức thu không còn coi quyền chia sẻ màn hình là đủ khi quyền Micro chưa được cấp.

## Thử lại trên xe

1. Cài đè APK Beta 6 lên bản Lite thử nghiệm đang dùng.
2. Kết nối Android Auto không dây. Trên điện thoại, mở **VietAuto → Trang chủ → Lite → Âm thanh Lite**.
3. Bấm **Cấp lại quyền âm thanh** (hoặc **Thiết lập âm thanh Lite**). Nút này bật âm thanh xe và chọn phương thức Tự động, sau đó hỏi quyền Micro nếu thiếu và xin quyền chia sẻ màn hình mới.
4. Cho phép các quyền Android yêu cầu, giữ điện thoại mở khóa và phát thử âm thanh. Nếu đã từ chối quyền Micro nhiều lần, chọn **Mở quyền ứng dụng** để cấp trong cài đặt Android.
5. Thử riêng ứng dụng nhạc bên ngoài và TubeHaus Player tích hợp. Trình phát tích hợp có đường âm thanh riêng; ứng dụng ngoài vẫn phụ thuộc khả năng thu âm của Android và ứng dụng nguồn.

Đã có quyền hoặc đã chọn được nguồn thu chưa chứng minh loa xe có tiếng. Nếu vẫn mất tiếng, cần báo cáo chẩn đoán/nhật ký kết nối sau khi tái hiện để phân biệt nguồn thu im lặng, lỗi nguồn thu và xe chưa cấp audio focus. Chưa xác nhận sửa được lỗi trên xe thật.

## Kiểm tra cục bộ

- 131 kiểm thử âm thanh trong 15 bộ: đều đạt, không bỏ qua kiểm thử nào. Có trường hợp nguồn thu ném lỗi khi bắt đầu/đang đọc và trường hợp có quyền chiếu nhưng thiếu quyền Micro.
- Không có điện thoại kết nối để lấy nhật ký hoặc thử trên xe trong phiên này.
