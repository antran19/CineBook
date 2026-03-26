# 📋 TỔNG KẾT DỰ ÁN CINEBOOK
> Hệ thống đặt vé xem phim trực tuyến — Spring Boot + Thymeleaf + SQL Server
> Cập nhật: 25/03/2026

---

## 🏗️ THÔNG TIN DỰ ÁN

| Mục | Chi tiết |
|-----|---------|
| **Tên dự án** | CineBook — Hệ thống đặt vé xem phim |
| **Framework** | Spring Boot 3.2.5 |
| **Language** | Java 17 |
| **Template Engine** | Thymeleaf + Layout Dialect |
| **Database** | SQL Server (JPA / Hibernate) |
| **Build Tool** | Maven 3.9.6 |
| **Security** | Spring Security 6 + BCrypt + Google OAuth2 |
| **Realtime** | WebSocket (chọn ghế + chat support) |
| **IDE** | NetBeans 8.x |
| **Chạy server** | `mvn spring-boot:run` |
| **Port** | http://localhost:8080 |

---

## 👤 TÀI KHOẢN MẪU

| Vai trò | Username | Password | Trang chính |
|---------|----------|----------|-------------|
| 🔴 ADMIN | `admin` | `admin123` | `/admin/dashboard` |
| 🟡 MANAGER | `quanlyrap` | `manager123` | `/manager/dashboard` |
| 🟢 STAFF | `nhanvien` | `staff123` | `/staff/dashboard` |
| 🔵 USER | `nguyenvana` | `123456` | Trang chủ `/` |

---

## ✅ CÁC TÍNH NĂNG ĐÃ HOÀN THÀNH (14 Phase)

### Phase 1-3: Nền tảng
- ✅ Entity, CRUD cơ bản
- ✅ Đăng nhập / Đăng ký (Spring Security + BCrypt)
- ✅ Homepage, danh sách phim, chi tiết phim

### Phase 4-5: Đặt vé
- ✅ Chọn ghế (sơ đồ phòng chiếu: Standard, VIP, Couple)
- ✅ Chọn combo bắp nước (Solo, Couple, Family)
- ✅ Tính tiền tự động (giá ghế × hệ số + combo)
- ✅ Xác nhận đặt vé + mã booking duy nhất

### Phase 6: Thanh toán
- ✅ VNPay QR Code (sandbox)
- ✅ MB Bank QR chuyển khoản

### Phase 7: Phân quyền 4 cấp
- ✅ ADMIN → Toàn quyền: quản lý phim, suất chiếu, đơn vé, user
- ✅ MANAGER → Quản lý rạp được gán, xem doanh thu
- ✅ STAFF → Soát vé, bán vé tại quầy
- ✅ USER → Đặt vé, xem lịch sử, đánh giá

### Phase 8: Loyalty (Thẻ thành viên)
- ✅ 4 hạng: Đồng → Bạc → Vàng → Kim Cương
- ✅ Tích điểm: 1.000₫ = 1 điểm
- ✅ Giảm giá theo hạng: 0% → 3% → 5% → 10%
- ✅ Tự động lên hạng khi đủ điểm

### Phase 9: Đánh giá phim
- ✅ Review + Star Rating (1-10 sao)
- ✅ Hiển thị điểm trung bình trên movie card

### Phase 10: Media & Search
- ✅ Nhúng trailer YouTube trên trang chi tiết phim
- ✅ Tìm kiếm phim theo tên (Search bar trên navbar)

### Phase 11: Dashboard
- ✅ Admin Dashboard với Chart.js
  - Biểu đồ doanh thu 7 ngày gần nhất
  - Top 5 phim bán chạy nhất
  - Tổng quan: số phim, doanh thu, đơn vé
- ✅ Fix Logout: POST + CSRF token

### Phase 12: Profile & Notifications
- ✅ **Quên mật khẩu**: Nhập email → link reset → đổi mật khẩu (token 30 phút)
- ✅ **Chỉnh sửa Profile**: Đổi họ tên, email, SĐT, ngày sinh + Đổi mật khẩu
- ✅ **Hệ thống thông báo**: 
  - Chuông 🔔 trên navbar
  - API REST: lấy thông báo, đếm chưa đọc, đánh dấu đã đọc
  - AJAX tự làm mới 30 giây/lần
  - Tự tạo thông báo khi đặt vé thành công

### Phase 13: Hủy vé + Poster + WebSocket ⭐ MỚI NHẤT
- ✅ **Hủy vé / Hoàn điểm (B6)**:
  - Chỉ hủy vé có status CONFIRMED
  - Chỉ được hủy trước 2 giờ so với giờ chiếu
  - Hoàn lại loyalty points cho user
  - SweetAlert2 xác nhận trước khi hủy
  - Tạo thông báo khi hủy vé
- ✅ **Upload poster phim (A7)**:
  - Admin upload ảnh poster (MultipartFile) khi thêm/sửa phim
  - 3 phim mẫu có poster thật (Avengers Endgame, Quỷ Nhập Tràng 2, Doraemon)
  - Serve file tĩnh từ thư mục `/uploads/`
  - Preview poster khi sửa phim
- ✅ **Chọn ghế Realtime (A1) — WebSocket**:
  - Khi user chọn ghế → broadcast lock cho các user khác cùng suất chiếu
  - Khi user bỏ chọn → broadcast unlock
  - Khi user ngắt kết nối → tự động unlock tất cả ghế
  - Hiển thị trạng thái kết nối (badge Realtime/Mất kết nối)
  - Chú thích "Người khác đang chọn" với màu cam + animation pulse
  - Auto-reconnect sau 3 giây nếu mất kết nối

### Phase 14: Voucher + Chat Support + Pre-Sale + Đa Định Dạng CGV ⭐ MỚI NHẤT
- ✅ **Mã giảm giá (Voucher/Promotion)**:
  - Ô nhập mã giảm giá trên trang xác nhận đặt vé
  - API validate mã + tính giảm giá realtime (AJAX)
  - Lưu discount vào Booking, hiển thị trên hóa đơn
  - Mã mẫu: `SALE20` (-20%), `WELCOME50K` (-50K), `CINEBOOK10` (-10%)
- ✅ **Chat Support WebSocket Realtime**:
  - WebSocket gửi/nhận tin nhắn realtime theo phòng
  - Floating chat widget (bubble) trên mọi trang
  - Typing indicator ("Đang nhập...")
  - Lịch sử chat lưu DB, load khi mở chat
  - Giao diện staff chat riêng
- ✅ **Đặt Trước Phim Sắp Chiếu (Pre-Sale)**:
  - Nút "Đặt trước ngay" cho phim COMING_SOON
  - Banner PRE-SALE + thông báo ngày khởi chiếu
  - Booking trạng thái `PRE_BOOKED` riêng
  - Dữ liệu mẫu: Doraemon + Mưa Đỏ
- ✅ **Đa Định Dạng Chiếu (Kiểu CGV)**:
  - 9 format: 2D, 3D, IMAX 2D, IMAX 3D, 4DX, ScreenX, Cine & Forêt, Starium, Gold Class
  - 3 ngôn ngữ: Phụ đề Tiếng Việt, Thuyết minh, Nguyên bản
  - Giá vé theo CGV: 2D=75K | 3D=100K | IMAX 2D=135K | IMAX 3D=150K | Gold Class=225K
  - Badge màu phân biệt trên suất chiếu
  - Admin/Manager chọn format/language khi tạo suất chiếu

---

## 📁 CẤU TRÚC DỰ ÁN

```
src/main/java/com/cinebook/
├── config/
│   ├── DataInitializer.java      # Khởi tạo dữ liệu mẫu
│   ├── SecurityConfig.java       # Cấu hình Spring Security
│   ├── WebConfig.java            # Serve file uploads
│   └── WebSocketConfig.java      # Cấu hình WebSocket
├── controller/
│   ├── AdminController.java      # CRUD phim, suất chiếu, vé (admin)
│   ├── AuthController.java       # Đăng nhập, đăng ký
│   ├── BookingController.java    # Luồng đặt vé + hủy vé + pre-booking
│   ├── ChatController.java       # Chat support API + lịch sử
│   ├── ForgotPasswordController.java  # Quên mật khẩu
│   ├── HomeController.java       # Trang chủ
│   ├── ManagerController.java    # Dashboard quản lý rạp
│   ├── MovieController.java      # Danh sách phim, chi tiết, review
│   ├── NotificationController.java    # API thông báo
│   ├── ProfileController.java    # Xem/sửa profile
│   └── StaffController.java      # Soát vé
├── model/
│   ├── entity/                   # 17 Entity: User, Movie, Cinema, Screen,
│   │                             #   Seat, Showtime, Booking, BookingSeat,
│   │                             #   BookingCombo, Combo, Review, Notification,
│   │                             #   PasswordResetToken, Genre, Promotion,
│   │                             #   ChatMessage, AuditLog
│   └── enums/                    # BookingStatus, PaymentMethod, PaymentStatus,
│                                 #   Role, MovieStatus, AgeRating, MembershipTier,
│                                 #   SeatType, ScreenType, ShowtimeFormat,
│                                 #   ShowtimeLanguage
├── repository/                   # JPA Repository cho mỗi entity
├── service/
│   ├── VNPayService.java         # Tích hợp VNPay
│   ├── PricingService.java       # Dynamic Pricing + giá theo format CGV
│   ├── QRCodeService.java        # Tạo QR code vé
│   └── EmailService.java         # Gửi email (quên MK, thông báo)
└── websocket/
    ├── SeatWebSocketHandler.java # WebSocket chọn ghế realtime
    └── ChatWebSocketHandler.java # WebSocket chat support

src/main/resources/
├── templates/
│   ├── layouts/                  # main-layout, admin-layout
│   ├── auth/                     # login, register, forgot/reset password
│   ├── booking/                  # select-seat, select-combo, confirm,
│   │                             #   payment, success, history
│   ├── movie/                    # list, detail, search
│   ├── admin/                    # dashboard, movies, showtimes, bookings,
│   │                             #   movie-form, cinemas, promotions, users
│   ├── manager/                  # dashboard, showtimes, bookings
│   ├── staff/                    # dashboard, verify
│   ├── chat/                     # staff-chat
│   ├── profile/                  # index, edit
│   └── home.html                 # Trang chủ
├── static/
│   ├── css/main.css              # CSS chính (dark theme)
│   └── js/                       # JavaScript
└── application.properties        # Cấu hình DB, VNPay, mail, OAuth2

uploads/                          # Thư mục chứa poster phim
├── avengers_new.jpg              # Poster Avengers Endgame
├── quy_nhap_trang_new.jpg        # Poster Quỷ Nhập Tràng 2
└── doraemon.png                  # Poster Doraemon
```

---

## 🔧 CÔNG NGHỆ SỬ DỤNG

| Công nghệ | Mục đích |
|-----------|---------|
| Spring Boot 3.2.5 | Backend framework |
| Spring Security 6 | Authentication + Authorization |
| Spring WebSocket | Chọn ghế realtime |
| Thymeleaf | Server-Side Rendering |
| Thymeleaf Layout Dialect | Template layout |
| JPA / Hibernate | ORM |
| SQL Server | Database |
| Lombok | Giảm boilerplate code |
| BCrypt | Mã hóa mật khẩu |
| Chart.js | Biểu đồ dashboard |
| SweetAlert2 | Popup thông báo đẹp |
| Bootstrap 5 | CSS framework |
| Bootstrap Icons | Icon |
| AOS.js | Scroll animation |
| VNPay SDK | Thanh toán online |

---

## 💡 SO SÁNH VỚI CGV THỰC TẾ

| Tính năng | CGV | CineBook |
|-----------|-----|----------|
| Đặt vé online | ✅ | ✅ |
| Chọn ghế realtime | ✅ | ✅ WebSocket |
| Thanh toán VNPay | ✅ | ✅ |
| QR chuyển khoản | ❌ | ✅ MB Bank |
| Thẻ thành viên | ✅ CGV Star | ✅ 4 hạng |
| Đánh giá phim | ✅ | ✅ |
| Phân quyền 4 cấp | ✅ | ✅ |
| Soát vé | ✅ QR scan | ✅ Nhập mã |
| Dashboard doanh thu | ✅ | ✅ Chart.js |
| Quên mật khẩu | ✅ | ✅ |
| Thông báo | ✅ | ✅ Bell + AJAX |
| Trailer phim | ✅ | ✅ YouTube |
| Upload poster | ✅ | ✅ MultipartFile |
| Hủy vé | ✅ | ✅ Trước 2h + hoàn điểm |
| Mã giảm giá (Voucher) | ✅ | ✅ AJAX validate |
| Chat hỗ trợ | ✅ | ✅ WebSocket + floating widget |
| Đặt trước (Pre-Sale) | ✅ | ✅ |
| Đa định dạng (2D/3D/IMAX) | ✅ | ✅ 9 format |
| Giá theo loại rạp | ✅ | ✅ Kiểu CGV |

---

## 🚀 CÁC TÍNH NĂNG "HÁI RA TIỀN" (ENTERPRISE/PRO FEATURES) CAO CẤP
*Để dự án đạt tầm cỡ hệ thống rạp lớn như CGV, Galaxy, hay Lotte và thực sự tối ưu doanh thu, đây là những tính năng đặc quyền nên phát triển:*

### 1. Tối Ưu Doanh Thu & Marketing (Revenue & Sales)
| Tính năng | Mô tả chi tiết | Độ khó | Tiềm năng |
|-----------|---------------|--------|-----------|
| **1. Subscription Model (Gói hội viên tháng)** | Gói VIP 99k/tháng hoặc 199k/tháng: Kích thích user trả phí định kỳ để nhận vé 2D miễn phí, free bắp nước size S, hoặc ưu tiên chọn ghế VIP. Cực kỳ hiệu quả để duy trì dòng tiền (MRR). | ⭐⭐⭐ | 💰💰💰💰 |
| **2. Flash Sale & Happy Hour** | Hệ thống CMS cho Marketing tự cài đặt các khung "Giờ Vàng Giá Sốc" (ví dụ: vé 45k lúc 9h sáng thứ 3) tự động bật/tắt để đẩy vé vào các khung giờ rạp ế khách. | ⭐⭐⭐ | 💰💰💰 |
| **3. B2B Corporate Portal** | Cổng bán sỉ cho Doanh nghiệp: Cho phép Cty mua gói 1000 vé/tháng làm quà tặng nhân viên. Hệ thống tự động sinh hàng loạt mã Voucher định danh. | ⭐⭐⭐⭐ | 💰💰💰💰💰 |
| **4. In-Seat F&B Delivery** | **Gọi đồ ăn tận ghế:** Khách đang xem phim có thể mở web, quét QR tại ghế, đặt thêm bắp nước. Staff nhận order qua tablet và mang đồ ăn vào tận ghế trong rạp. | ⭐⭐⭐ | 💰💰💰 |

### 2. Trải Nghiệm Khách Hàng (User Experience / Retention)
| Tính năng | Mô tả chi tiết | Độ khó | Tiềm năng |
|-----------|---------------|--------|-----------|
| **5. AI Recommendation** | **Gợi ý bằng AI:** Dựa trên lịch sử xem, điểm đánh giá, thể loại yêu thích để gửi Email/Push Notification "Dành riêng cho bạn" khi có phim mới hợp gu. | ⭐⭐⭐⭐ | 💰💰💰 |
| **6. Social Booking (Split Bill)** | **Mua vé nhóm & Chia tiền:** Chủ room đặt 5 vé cạnh nhau, web tự tạo link Momo/VNPay hoặc QR để gửi cho 4 người bạn chia tiền. Phù hợp giới trẻ. | ⭐⭐⭐ | 💰💰 |
| **7. Gamification & Mini-games** | Vòng quay may mắn, điểm danh mỗi ngày hoặc "Xem 5 phim bom tấn nhận Móc khóa độc quyền". Trực tiếp giữ chân user ở lại hệ thống thay vì ra rạp khác. | ⭐⭐⭐ | 💰💰💰 |
| **8. Kiosk Self-Service** | Giao diện riêng cho màn hình cảm ứng đặt tại Rạp. Khách tự chọn phim, quét mã QR thanh toán (Zero touch), không cần nhân viên quầy vé. | ⭐⭐⭐ | 💰💰💰 |

### 3. Vận Hành & Phân Tích Dữ Liệu (Operations & Data)
| Tính năng | Mô tả chi tiết | Độ khó | Tiềm năng |
|-----------|---------------|--------|-----------|
| **9. Advanced CRM & Heatmap** | Phân tích dữ liệu lớn (Dữ liệu Demographic): Độ tuổi nào hay xem rạp nào lúc mấy giờ? Heatmap cho thấy khu vực ghế nào ít được chọn để Marketing ra tay. | ⭐⭐⭐⭐⭐ | 💰💰💰💰 |
| **10. E-Ticket & Apple/Google Wallet** | Vé điện tử tích hợp thẳng vào Apple Wallet / Google Wallet. Khi khách hàng tới gần rạp (Geofencing), điện thoại tự động hiển thị mã QR vé lên màn hình khóa. | ⭐⭐⭐⭐ | 💰💰 |

---
*Bản Cập Nhật Định Hướng Chuyên Nghiệp — Hệ Thống CineBook 2026*
