# VietAuto 1.1.0 Beta 2 · TubeHaus Player

Chọn **Trang chủ → Lite** để tắt ADB và giữ chế độ Lite trong suốt phiên. Chỉ xem video khi đỗ xe. Nếu xe báo đang di chuyển, VietAuto ẩn hình và có thể tiếp tục phát tiếng.

## Thử khóa máy với một tệp video

1. Trong thẻ TubeHaus Player, bấm **Chọn tệp video trên máy**. Chọn một video mà Android cho phép mở, ví dụ tệp MP4 trong thư mục Tải xuống. Các bản tải xuống nằm riêng trong ứng dụng TubeHaus có thể không xuất hiện.
2. Kết nối xe bằng cáp hoặc không dây. Trên màn hình xe, mở **TubeHaus Player**.
3. Khi có hình và tiếng, khóa điện thoại bằng nút nguồn. Thử tạm dừng, phát tiếp và tua từ màn hình xe.
4. Để đổi video, chọn tệp khác trên điện thoại. VietAuto chỉ nhớ lựa chọn trong tiến trình đang chạy.

## Xem video trực tuyến từ máy chủ TubeHaus

1. Mở **Máy chủ TubeHaus cho video trực tuyến**, nhập địa chỉ HTTPS của máy chủ TubeHaus có hỗ trợ HLS rồi lưu. Địa chỉ phải truy cập được từ điện thoại khi kết nối xe. Trang giới thiệu và trang GitHub của TubeHaus không phải máy chủ phát.
2. Nếu cần đăng nhập, mở **TubeHaus Web** trên xe và đăng nhập khi xe đỗ. Trình phát dùng cookie web cho các yêu cầu HTTPS cùng máy chủ và cổng. Phiên đăng nhập trong ứng dụng TubeHaus riêng không được chuyển sang VietAuto.
3. Trong TubeHaus Web, mở trang video rồi chọn **Phát trên xe**. Hoặc sao chép liên kết video từ TubeHaus, dán vào thẻ Lite trên điện thoại, bấm **Chọn cho TubeHaus Player** rồi mở **TubeHaus Player** trên xe.
4. Khóa điện thoại sau khi video bắt đầu. Nếu gặp lỗi HLS, kiểm tra đăng nhập, kết nối mạng và khả năng phục vụ đường dẫn `/api/p/hls/<id>.m3u8` của máy chủ. Bản này dành cho video theo yêu cầu. Luồng trực tiếp, máy chủ yêu cầu tiêu đề xác thực riêng và luồng chuyển sang tên miền khác có thể không phát được.

## Phân biệt hai cách xem

**TubeHaus Player** dùng trình phát của VietAuto, màn hình ảo riêng và kênh âm thanh của xe. Không cần cấp quyền chiếu màn hình hoặc Trợ năng cho tính năng này.

**TubeHaus · Chiếu** vẫn dùng màn hình thật và dừng khi khóa máy. Nếu chỉ cài ứng dụng TubeHaus và không có máy chủ, cách này vẫn cần mở khóa để xem trực tuyến. Xem [hướng dẫn Beta 1](LITE-1.1.0-beta1.md).

Chưa kiểm chứng trên xe thật. Khi thử với VF6, hãy kiểm tra cả USB và kết nối không dây, khóa máy ít nhất 5 phút rồi mở khóa và kiểm tra đồng bộ tiếng, hình, phím điều khiển và khả năng kết nối lại.
