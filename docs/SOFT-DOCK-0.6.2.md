# VietAuto 0.6.2 beta 1 — ô bo tròn, kéo đường chia và dock gọn

- Các ô màn hình có góc bo 18 dp, khoảng chia 12 dp và viền nhẹ. Ô đang chọn có viền nhấn dịu.
- Tay kéo hiện ngay trên đường chia khi có quyền chỉnh bố cục; không cần mở chế độ chỉnh trước. Chạm giữ và kéo tay nắm sang trái/phải hoặc lên/xuống. Đường chỉ dẫn đi theo ngón tay, kích thước ô được áp dụng và lưu khi thả để tránh liên tục tạo lại màn hình ảo trong lúc kéo. Hủy cử chỉ giữ nguyên tỉ lệ cũ.
- Giữ giới hạn kích thước tối thiểu, tỉ lệ các ô lân cận và danh tính app. Không bật kéo khi đang chọn/đổi app hoặc khi chính sách hiện tại không cho chỉnh.
- Dock vừa giảm từ 72 dp × mức phóng điều khiển xuống 60 dp × mức phóng tối đa 1,15; các nút giữ vùng bấm tối thiểu 48 dp. Bốn kích thước vẫn chỉnh được, bo tròn/nền mờ/tự ẩn/nút nổi giữ nguyên.

## Thẻ YouTube Music

Vào **Cài đặt → Thanh dock → Thẻ nhạc YouTube Music trên dock**, bật công tắc. Cài YouTube Music trên điện thoại, cấp **Truy cập thông báo** cho VietAuto và bắt đầu phát một bài trong YouTube Music.

Dock ngang hiện ảnh bìa, tên bài, nghệ sĩ, bài trước, phát/tạm dừng và bài tiếp. Dock dọc dùng ảnh bìa cùng các nút để phù hợp chiều rộng nhỏ. Thẻ theo dõi riêng gói `com.google.android.apps.youtube.music`; không gửi lệnh sang app nhạc khác. Nút nào phiên nhạc không hỗ trợ sẽ mờ đi. Chạm ảnh bìa mở YouTube Music trong ô đang chọn theo quyền và chính sách hiện có.

Đây là thẻ điều khiển do VietAuto vẽ, sử dụng MediaSession của YouTube Music; chưa phải khả năng nhúng widget Android nguyên bản hay gán mọi widget từ điện thoại. Khi chưa phát nhạc, chưa có phiên media hoặc thiếu quyền, thẻ hiện lời nhắc và các nút điều khiển bị vô hiệu hóa. Một số hạn chế phát nền/phát nhạc của tài khoản và ứng dụng vẫn áp dụng.

Nguồn API quyền truy cập phiên nhạc: [Android MediaSessionManager](https://developer.android.com/reference/android/media/session/MediaSessionManager#getActiveSessions(android.content.ComponentName)).

Bản thử nghiệm dùng applicationId cũ, versionCode 12, cùng chứng thư ký để cài đè. Chưa xác nhận kéo ô, clip TextureView và điều khiển YouTube Music trên S24 Ultra/VF6 thực tế; cần thử thiết bị. Cầu nối ADB qua thông báo và màn đen OLED từ 0.6.1 được giữ lại.

Hai ảnh dưới được dựng bằng Compose/Layoutlib với theme xe và mức phóng điều khiển 1,5 (dock tự giới hạn 1,15). Nội dung ô là minh họa; thẻ nhạc đang ở trạng thái chưa có phiên YouTube Music. Hai trường hợp dựng ngang/dọc đã chạy thành công, không phải ảnh chụp trên xe.

![Dock gọn phía dưới và các ô bo tròn](images/soft-dock-0.6.2-bottom.png)

![Dock dọc có điều khiển nhạc](images/soft-dock-0.6.2-left.png)
