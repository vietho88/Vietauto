# VietAuto 0.6.0 beta 1 — ADB và màn đen OLED

Bản thử nghiệm dành cho Samsung S24 Ultra / VF6. Chưa xác nhận trên điện thoại hoặc xe thực; cần người dùng kiểm tra. Giữ bản ổn định 0.5.0 trong luồng cập nhật tự động.

## Cài đặt và kết nối ADB

1. Ngắt kết nối xe, cài APK đè lên VietAuto hiện có. APK dùng cùng chứng thư ký với bản 0.5.0, versionCode 10. Không cần gỡ ứng dụng.
2. Kết nối Wi-Fi; bật Tùy chọn nhà phát triển và Gỡ lỗi không dây trên điện thoại.
3. Mở VietAuto → Cài đặt → Cầu nối ADB. Dùng chia đôi màn hình điện thoại để giữ cửa sổ **Ghép nối thiết bị bằng mã** trong Cài đặt mở trong khi nhập cổng ghép đôi và mã 6 số vào VietAuto.
4. Bấm Ghép đôi, trở về trang Gỡ lỗi không dây. Nhập **cổng kết nối**, khác cổng ghép đôi, rồi bấm Kết nối ADB. Máy chủ cố định là chính điện thoại (127.0.0.1).
5. Bấm Cấp quyền qua cầu nối ADB, xem kết quả và cấp thủ công những quyền Android còn yêu cầu. Kết nối xe; thử mở ứng dụng trong từng ô và bật âm thanh điện thoại trên xe.

ADB được ưu tiên cho trình mở ứng dụng, cấp quyền và thu âm thanh qua AudioPolicy. AudioPolicy thất bại có thể chuyển sang các phương thức âm thanh hiện có. Muốn quay lại dùng Shizuku cho trình mở ứng dụng, ngắt cầu nối ADB trong VietAuto trước.

Không có tự tìm cổng qua mDNS, tự ghép đôi qua Trợ năng hay tự nối lại sau khởi động trong bản beta này. Sau khi khởi động lại điện thoại/ứng dụng hoặc đổi mạng/cổng, cần mở VietAuto và kết nối lại. Android/Samsung có thể chặn một số thao tác shell; có kết nối ADB không đồng nghĩa mọi helper đã hoạt động. Micro xe vẫn dùng các phương thức cũ.

## Màn đen OLED

Vào Cài đặt → Màn hình đen OLED, bật công tắc và cho phép **Hiện trên ứng dụng khác**. Nếu vừa cấp quyền, tắt/bật công tắc lại hoặc kết nối lại xe.

- Sau 5 giây kết nối xe, phủ màu đen #000000 lên phần màn hình điện thoại được Android cho phép phủ; giảm độ sáng cửa sổ này.
- Chạm đúp để gỡ lớp phủ. Lớp phủ không tự bật lại trong cùng phiên sau thao tác đó.
- Ngắt kết nối xe hoặc tắt công tắc sẽ gỡ lớp phủ. Không đổi độ sáng hệ thống đã lưu, không khóa hay đưa điện thoại vào trạng thái ngủ.
- Dùng với ứng dụng trong ô màn hình ảo. Khi phản chiếu toàn màn hình điện thoại, lớp phủ có thể xuất hiện cả trên xe.
- Thanh trạng thái, điều hướng và các cửa sổ hệ thống có thể vẫn hiện theo quy định của Android. Tiết kiệm điện phụ thuộc màn hình OLED và điều kiện sử dụng, chưa có đo lường mức giảm pin/nhiệt.

## Nội dung cần thử

Kiểm tra ghép đôi và kết nối khi Shizuku đã dừng; mở Maps trong ô; đổi ứng dụng trong ô; phát nhạc và nghe hướng dẫn đường trên loa xe; ngắt ADB để xem trạng thái cập nhật. Với OLED, kiểm tra mốc 5 giây, chạm đúp, rút kết nối và tắt công tắc. Gửi lại trạng thái hiển thị cùng thao tác gây lỗi nếu có.

Khóa ADB được tạo riêng trong vùng dữ liệu nội bộ không sao lưu của ứng dụng. Mã ghép đôi chỉ dùng trong bộ nhớ; không gửi lên GitHub. Không có ô nhập lệnh shell tùy ý. Các helper cố định dùng token ngẫu nhiên một lần để trả Binder và kiểm tra UID ứng dụng khi thực thi.
