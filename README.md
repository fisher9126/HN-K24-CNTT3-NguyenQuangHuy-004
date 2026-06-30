# HACKATHON MÔN AI APPLICATION IN ACTION - ĐỀ 004

**Sinh viên:** Nguyễn Quang Huy  
**Lớp:** HN-K24-CNTT3  
**Mã đề:** 004  

---

## Cấu trúc thư mục

```
HN-K24-CNTT3-NguyenQuangHuy-004
├── src
│   ├── refactoring        # Code Phần 1 - Tái cấu trúc EnrollmentService
│   │   ├── DiscountStrategy.java
│   │   ├── EarlyBirdDiscount.java
│   │   ├── AlumniDiscount.java
│   │   ├── PaymentProcessor.java
│   │   ├── StripePaymentProcessor.java
│   │   ├── BankTransferPaymentProcessor.java
│   │   ├── InstallmentPaymentProcessor.java
│   │   ├── NotificationService.java
│   │   ├── EmailNotificationService.java
│   │   └── EnrollmentService.java
│   └── security           # Code Phần 2 - Sửa lỗi JWT Filter
│       ├── JwtAuthenticationFilter.java
│       ├── JwtAuthenticationEntryPoint.java
│       └── SecurityConfig.java
├── docs
│   └── erd_diagram.mmd    # Mã Mermaid vẽ ERD (Phần 3)
├── README.md              # Báo cáo này
└── .gitignore
```

---

## PHẦN 1: TÁI CẤU TRÚC HỆ THỐNG ĐỂ DỄ MỞ RỘNG

### 1.1. Mục tiêu kỹ thuật

Áp dụng **Strategy Pattern** và **Dependency Injection** để bóc tách 3 mối quan tâm (concerns) ra khỏi hàm `enroll()`:

| Concern | Giải pháp | Nguyên tắc SOLID |
|---------|-----------|------------------|
| Tính khuyến mãi | `DiscountStrategy` interface + từng class implement | **OCP** - Open/Closed Principle |
| Xử lý thanh toán | `PaymentProcessor` interface + từng class implement | **OCP** + **SRP** |
| Gửi thông báo | `NotificationService` interface | **DIP** - Dependency Inversion |

**Kết quả:** Thêm loại khuyến mãi mới, phương thức thanh toán mới (trả góp), hoặc kênh thông báo mới chỉ cần tạo class mới implement interface tương ứng — **không cần sửa hàm `enroll()` cốt lõi**.

### 1.2. Lịch sử Prompt (Prompt Chain)

**Prompt 1 - Phân tích vấn đề:**
> "Phân tích đoạn code EnrollmentService sau đây và chỉ ra các vi phạm nguyên tắc SOLID. Code hiện tại gộp logic tính khuyến mãi (EARLYBIRD, ALUMNI), xử lý thanh toán (STRIPE, BANK_TRANSFER), cấp quyền truy cập, và gửi email thông báo vào cùng một hàm enroll(). Hãy liệt kê cụ thể từng vấn đề."

**Prompt 2 - Thiết kế giải pháp:**
> "Dựa trên phân tích trên, hãy thiết kế lại hệ thống sử dụng Strategy Pattern cho phần khuyến mãi và thanh toán, đảm bảo: (1) Thêm mã khuyến mãi mới không sửa hàm enroll(), (2) Thêm phương thức thanh toán mới như trả góp (INSTALLMENT) không sửa hàm cốt lõi, (3) Thay đổi hình thức thông báo (SMS thay email) không ảnh hưởng logic nghiệp vụ. Đưa ra sơ đồ class và interface cần tạo."

**Prompt 3 - Sinh code:**
> "Viết mã Java cho toàn bộ thiết kế trên, bao gồm: DiscountStrategy interface và 2 implementation (EarlyBirdDiscount, AlumniDiscount), PaymentProcessor interface và 3 implementation (Stripe, BankTransfer, Installment), NotificationService interface và EmailNotificationService, EnrollmentService mới sử dụng dependency injection qua constructor."

**Prompt 4 - Kiểm tra mở rộng:**
> "Thêm một loại khuyến mãi mới STUDENT_DISCOUNT giảm 20% vào hệ thống đã tái cấu trúc. Chứng minh rằng không cần sửa EnrollmentService."

### 1.3. Phân tích lỗi AI

**Lỗi AI lần sinh code đầu tiên:** AI ban đầu sử dụng `@Autowired` field injection thay vì constructor injection cho `EnrollmentService`. Cụ thể:

```java
// Code AI sinh lần đầu (SAI):
@Autowired
private List<DiscountStrategy> discountStrategies;
@Autowired
private List<PaymentProcessor> paymentProcessors;
```

**Vấn đề:** Field injection khiến class không thể test độc lập (phụ thuộc Spring container), vi phạm nguyên tắc DIP vì class bị coupling chặt với framework.

**Cách khắc phục:** Yêu cầu AI chuyển sang **constructor injection**, tường minh các dependency và dễ viết unit test với mock objects:

```java
// Code đã sửa (ĐÚNG):
public EnrollmentService(List<DiscountStrategy> discountStrategies,
                         List<PaymentProcessor> paymentProcessors,
                         NotificationService notificationService) {
    this.discountStrategies = discountStrategies;
    this.paymentProcessors = paymentProcessors;
    this.notificationService = notificationService;
}
```

---

## PHẦN 2: DEBUGGING BẢO MẬT VÀ XỬ LÝ LỖI HỆ THỐNG

### 2.1. Phân tích nguyên nhân gốc rễ (Root Cause Analysis)

**Luồng lỗi xảy ra:**

```
Request không có header Authorization
  → authHeader = null
    → authHeader.substring(7)  ← NullPointerException tại đây
      → Exception không được catch
        → Servlet container trả HTTP 500 Internal Server Error
```

**3 lỗi bảo mật nghiêm trọng trong code gốc:**

| # | Lỗi | Mức độ | Giải thích |
|---|------|--------|------------|
| 1 | Không kiểm tra `authHeader == null` | **Critical** | Mọi request không có token đều crash server |
| 2 | Không kiểm tra prefix `"Bearer "` | **High** | Header với giá trị khác cũng bị xử lý sai |
| 3 | Hardcode `SECRET_KEY` trong source code | **Critical** | Secret key lộ ra khi push code lên repository |

### 2.2. Giải pháp: AuthenticationEntryPoint (Xử lý tập trung)

**Tại sao KHÔNG nên chỉ dùng try-catch bên trong Filter?**

1. **Vi phạm SRP:** Filter có trách nhiệm xác thực, không phải format response lỗi. Nếu mỗi filter tự handle lỗi thì mỗi filter trả format khác nhau.

2. **Không nhất quán:** Lỗi JWT hết hạn, lỗi thiếu token, lỗi sai format token... nếu xử lý rải rác sẽ trả response khác nhau, client khó xử lý.

3. **Bỏ sót case:** Try-catch chỉ bắt exception trong block đó. Nếu có filter khác trong chain cũng cần xác thực, phải copy-paste logic try-catch.

4. **Spring Security đã có cơ chế:** `AuthenticationEntryPoint` là điểm xử lý tập trung của framework, được gọi tự động khi request không authenticated mà truy cập endpoint protected.

**Giải pháp 2 lớp:**

- **Lớp 1 - `JwtAuthenticationFilter`:** Kiểm tra null, parse token, set authentication. Nếu token lỗi → clear context (không throw exception) → request tiếp tục nhưng không có authentication.

- **Lớp 2 - `JwtAuthenticationEntryPoint`:** Spring Security tự động gọi khi request không authenticated mà truy cập endpoint protected. Trả về JSON response thống nhất:

```json
{"error": "MISSING_TOKEN", "message": "Authorization header is required..."}
{"error": "INVALID_TOKEN_FORMAT", "message": "Authorization header must start with 'Bearer '..."}
{"error": "INVALID_OR_EXPIRED_TOKEN", "message": "The provided token is invalid..."}
```

### 2.3. Lịch sử Prompt (Prompt Chain)

**Prompt 1 - Điều tra lỗi:**
> "Phân tích đoạn code JwtAuthenticationFilter.java sau và log lỗi NullPointerException: Cannot invoke String.substring(int) because authHeader is null. Giải thích luồng xử lý từng bước khi một request KHÔNG có header Authorization đi qua filter này."

**Prompt 2 - Tìm giải pháp:**
> "Đề xuất giải pháp xử lý lỗi xác thực JWT tập trung trong Spring Security, đảm bảo: (1) Mọi lỗi liên quan authentication trả về JSON format đồng nhất, (2) Không dùng try-catch đơn thuần trong filter. Giải thích tại sao AuthenticationEntryPoint tốt hơn try-catch."

**Prompt 3 - Sinh code:**
> "Viết mã Java cho 3 file: JwtAuthenticationFilter.java đã sửa (kiểm tra null, không hardcode secret key, bắt exception JWT đúng cách), JwtAuthenticationEntryPoint.java (trả JSON error response tùy loại lỗi), SecurityConfig.java (đăng ký filter và entry point)."

### 2.4. Phân tích lỗi AI

**Lỗi AI lần đầu:** AI vẫn giữ `SECRET_KEY` hardcode trong filter thay vì inject từ `application.properties`. Khi được hỏi lại, AI mới chuyển sang dùng `@Value("${jwt.secret}")` để đọc từ config file, loại bỏ rủi ro lộ secret key trong source code.

---

## PHẦN 3: PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG VỚI AI

### 3.1. Nhiệm vụ 1: Đề xuất Tech Stack

**Prompt đã dùng:**
> "Bạn là System Architect, hãy đề xuất Tech Stack cho nền tảng E-Learning 'Rikkei LMS' với các yêu cầu: Quản lý 3 loại user (Student, Instructor, Moderator), chia sẻ doanh thu 70/30, khuyến mãi gộp khi mua từ 2 khóa, gói Subscription Pro, theo dõi tiến độ học tập đồng bộ realtime giữa các thiết bị. Yêu cầu: tối ưu hóa lưu trữ tiến độ học tập. Giải thích lý do cho từng lựa chọn."

**Giải pháp đề xuất:**

| Layer | Công nghệ | Lý do |
|-------|-----------|-------|
| **Backend** | Spring Boot 3 + Java 17 | Ecosystem lớn, Spring Security xử lý phân quyền 3 role tốt, Spring Data JPA cho nghiệp vụ phức tạp |
| **Database chính** | PostgreSQL | Hỗ trợ JSONB cho metadata khóa học linh hoạt, transaction ACID cho tính toán doanh thu/thanh toán |
| **Cache & Progress** | Redis | Lưu tiến độ học tập realtime (lastPosition, isCompleted) với write-through cache, đồng bộ nhanh giữa các thiết bị |
| **Message Queue** | RabbitMQ | Xử lý bất đồng bộ: tính doanh thu, gửi email, cập nhật tiến độ từ Redis xuống PostgreSQL |
| **Frontend** | React + TypeScript | Component-based phù hợp video player, progress tracker |
| **Video Storage** | AWS S3 + CloudFront | CDN phân phối video nhanh, presigned URL bảo mật nội dung |
| **Payment** | Stripe API | Hỗ trợ card quốc tế, subscription billing, installment |

**Giải pháp tối ưu lưu trữ tiến độ:**
- **Redis** lưu tiến độ realtime (mỗi 5 giây cập nhật `lastPositionSeconds`) → không tạo áp lực lên database chính.
- **Batch job** mỗi 5 phút sync từ Redis xuống PostgreSQL → đảm bảo dữ liệu persistent.
- Khi sinh viên đổi thiết bị → đọc từ Redis (nhanh) → tiếp tục học từ đúng vị trí.

**Nhận xét phản biện:**

 **Đồng ý:** Dùng Redis cho tiến độ học tập là hợp lý — write throughput cao, latency thấp, phù hợp cho dữ liệu cập nhật liên tục. PostgreSQL cho dữ liệu nghiệp vụ (thanh toán, enrollment) cần ACID.

 **Phản đối một phần:** AI đề xuất dùng **MongoDB** thay PostgreSQL cho khóa học. Tôi phản đối vì:
- Nghiệp vụ chia doanh thu 70/30 và khuyến mãi gộp cần **transaction ACID** — MongoDB chỉ hỗ trợ multi-document transaction từ v4.0 và performance kém hơn PostgreSQL.
- Quan hệ User-Course-Enrollment-Payment có tính relational rõ ràng, dùng NoSQL sẽ phải duplicate data và dễ inconsistent.
- PostgreSQL đủ linh hoạt với JSONB nếu cần lưu trữ dữ liệu phi cấu trúc.

### 3.2. Nhiệm vụ 2: Phân tích thực thể (Entity Analysis)

**Prompt đã dùng:**
> "Dựa trên nghiệp vụ Rikkei LMS (quản lý user 3 role, khóa học có section/lesson, ghi danh, thanh toán chia doanh thu 70/30, khuyến mãi gộp mua 2+ khóa giảm 15%, gói Subscription Pro, theo dõi tiến độ từng video/bài tập), hãy bóc tách và liệt kê tất cả các Entity cốt lõi của database, bao gồm tên entity, các thuộc tính quan trọng, và kiểu dữ liệu."

**Danh sách Entities:**

| # | Entity | Mô tả | Thuộc tính chính |
|---|--------|--------|------------------|
| 1 | **User** | Người dùng hệ thống | id, email, password, fullName, role (STUDENT/INSTRUCTOR/MODERATOR), isActive |
| 2 | **Course** | Khóa học | id, instructorId, title, price, level (BASIC/ADVANCED), status |
| 3 | **CourseSection** | Chương trong khóa học | id, courseId, title, orderIndex |
| 4 | **Lesson** | Bài học (video/bài tập) | id, sectionId, title, videoUrl, durationSeconds, type (VIDEO/EXERCISE) |
| 5 | **Enrollment** | Ghi danh học viên | id, studentId, courseId, paidAmount, enrolledAt, status |
| 6 | **LearningProgress** | Tiến độ từng bài | id, enrollmentId, lessonId, isCompleted, lastPositionSeconds, lastAccessedAt |
| 7 | **Payment** | Thanh toán | id, enrollmentId, amount, platformFee (30%), instructorRevenue (70%), method, status |
| 8 | **Subscription** | Gói Pro | id, userId, plan (FREE/PRO), startDate, endDate, isActive |
| 9 | **Coupon** | Mã khuyến mãi | id, code, discountType, discountValue, validFrom, validTo, maxUsage |
| 10 | **Cart** | Giỏ hàng | id, studentId, createdAt |
| 11 | **CartItem** | Item trong giỏ | id, cartId, courseId |
| 12 | **Order** | Đơn hàng (hỗ trợ mua gộp) | id, studentId, couponId, subtotal, discountAmount, totalAmount |
| 13 | **OrderItem** | Khóa học trong đơn hàng | id, orderId, courseId, price |
| 14 | **Review** | Đánh giá khóa học | id, studentId, courseId, rating, comment |

### 3.3. Nhiệm vụ 3: Sơ đồ ERD

**Prompt đã dùng:**
> "Tạo mã Mermaid erDiagram cho tất cả 14 entity đã liệt kê ở trên, bao gồm đầy đủ thuộc tính, khóa chính (PK), khóa ngoại (FK), và quan hệ giữa các bảng. Đảm bảo thể hiện quan hệ 1-N, N-N đúng ngữ nghĩa nghiệp vụ."

**File mã ERD:** `docs/erd_diagram.mmd`

Để render sơ đồ ERD, sử dụng một trong các cách sau:
- **Mermaid Live Editor:** Truy cập https://mermaid.live, paste nội dung file `erd_diagram.mmd` vào editor
- **VS Code:** Cài extension "Mermaid Preview", mở file `.mmd` và preview
- **GitHub:** GitHub tự động render Mermaid trong file markdown

**Các quan hệ chính trong ERD:**

```
User ──1:N──> Course (Instructor tạo nhiều khóa học)
User ──1:N──> Enrollment (Student ghi danh nhiều khóa)
User ──1:1──> Subscription (Mỗi user 1 gói subscription)
Course ──1:N──> CourseSection ──1:N──> Lesson
Enrollment ──1:N──> LearningProgress (Theo dõi từng bài)
Enrollment ──1:1──> Payment (Mỗi ghi danh 1 thanh toán)
User ──1:1──> Cart ──1:N──> CartItem
User ──1:N──> Order ──1:N──> OrderItem
Order ──N:1──> Coupon (Nhiều đơn dùng chung 1 coupon)
```

---

## TỔNG KẾT

| Phần | Nội dung | Giải pháp chính |
|------|----------|-----------------|
| 1 | Tái cấu trúc EnrollmentService | Strategy Pattern + DI tách Discount, Payment, Notification |
| 2 | Sửa lỗi JWT 500 → 401 JSON | Null-check trong Filter + AuthenticationEntryPoint tập trung |
| 3 | Thiết kế hệ thống Rikkei LMS | Spring Boot + PostgreSQL + Redis, 14 Entities, ERD Mermaid |
