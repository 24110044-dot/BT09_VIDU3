# IOTSTAR SHOP

IOTSTAR SHOP là ứng dụng web quản lý tài khoản và danh mục sản phẩm, xây dựng bằng Java 17, Spring Boot 4.2.0, Spring Security, Spring Data JPA, Thymeleaf và SQL Server. Ứng dụng phục vụ hai nhóm người dùng: `ROLE_USER` quản lý sản phẩm của mình và `ROLE_ADMIN` quản lý người dùng, xem toàn bộ sản phẩm và điều khiển trạng thái hiển thị sản phẩm.

Ngoài các luồng chính, project có xác minh OTP qua email, khôi phục mật khẩu, tải ảnh sản phẩm/avatar lên Cloudinary và giao diện Black – Fire Red – Purple Neon. Profile/avatar và chức năng ẩn sản phẩm là phần mở rộng được triển khai trong source, không phải yêu cầu bắt buộc của tài liệu bài tập gốc.

## Chức năng hiện có

- Đăng ký tài khoản, gửi/xác minh OTP email và đăng nhập bằng Spring Security.
- Gửi lại OTP đăng ký; quên mật khẩu, xác minh OTP và đặt mật khẩu mới.
- Quản lý User: CRUD, tìm kiếm username/email/full name, phân trang, phân quyền và đếm số Product theo User.
- Quản lý Product: CRUD, tìm kiếm tên/mô tả, phân trang, gán chủ sở hữu theo tài khoản đăng nhập và tải ảnh.
- Admin có thể ẩn/hiện Product mà không xóa dữ liệu. Product ẩn không xuất hiện với User thường.
- Dashboard hiển thị tổng số User và Product. Admin thấy tổng Product gồm cả sản phẩm ẩn; người dùng khác chỉ tính sản phẩm đang hiển thị.
- Profile chỉ đọc thông tin tài khoản và cho phép người dùng cập nhật/xóa avatar của chính mình.

## Công nghệ và phiên bản đã xác minh

Các phiên bản runtime/dependency dưới đây được kiểm tra từ `pom.xml`, Maven Wrapper, `java -version` và `.\mvnw.cmd dependency:tree`. Phiên bản Spring được Spring Boot quản lý; project không ghi đè riêng các dependency đó.

| Công nghệ | Phiên bản / phạm vi |
|---|---|
| Java | Eclipse Temurin 17.0.21; compiler release 17 |
| Spring Boot | 4.2.0 |
| Spring Security | 7.2.0 (Spring Boot quản lý) |
| Spring Framework | 7.1.0 (Spring Boot quản lý) |
| Spring Data JPA | 4.2.0 (Spring Boot quản lý) |
| Hibernate ORM | 7.4.15.Final (Spring Boot quản lý) |
| Thymeleaf | 3.1.7.RELEASE; Spring Security extras 3.1.7.RELEASE |
| Jakarta Validation | Hibernate Validator 9.1.6.Final (Spring Boot quản lý) |
| MapStruct | 1.6.3 |
| Microsoft SQL Server JDBC | 13.6.2.jre11 (Spring Boot quản lý) |
| Spring Mail | Spring Boot starter 4.2.0 |
| Cloudinary | `cloudinary-http5` 2.0.0 |
| H2 | 2.5.252, test scope only |
| Maven Wrapper | Apache Maven 3.10.3 |

`thymeleaf-extras-springsecurity6` là artifact ID khai báo trong `pom.xml`; dependency đã resolve là 3.1.7.RELEASE. Spring Security runtime thực tế được Spring Boot quản lý ở phiên bản 7.2.0.

## Kiến trúc và cấu trúc

Luồng xử lý chính:

```text
Thymeleaf → Controller → Service → Repository → JPA/Hibernate → SQL Server
```

- **Thymeleaf** hiển thị trang, binding form, lỗi validation và CSRF token.
- **Controller** nhận HTTP request, xác thực dữ liệu đầu vào, gọi nghiệp vụ và trả view/redirect/JSON.
- **Service** thực hiện nghiệp vụ, phân quyền theo chủ sở hữu, mã hóa mật khẩu và phối hợp SQL Server với Cloudinary/email.
- **Repository** cung cấp truy vấn Spring Data JPA, tìm kiếm, phân trang và thống kê.
- **Entity/JPA/Hibernate** ánh xạ các bảng hiện có. Ứng dụng chính dùng `ddl-auto=validate`, không tự tạo hoặc sửa schema.

Các package thực tế trong `src/main/java/com/example/vidu3`:

| Package | Trách nhiệm |
|---|---|
| `config` | `SecurityConfig`, `CloudinaryConfig` |
| `controller` | Auth, dashboard, User, Product, Profile/avatar, error và xử lý upload quá cỡ |
| `dto` | Request/form DTO và response avatar |
| `entity` | `Role`, `User`, `Product`, `OtpToken` |
| `mapper` | MapStruct `UserMapper`, `ProductMapper` |
| `repository` | Repository JPA cho bốn entity |
| `security` | `CustomUserDetails`, `CustomUserDetailsService` |
| `service`, `service.impl` | Contract và nghiệp vụ Auth, OTP, email, Cloudinary, User, Product, Profile avatar |

Các tài nguyên giao diện nằm trong `src/main/resources/templates`, `static/css` và `static/js`.

## Database và entity

Database đang dùng là `webst3` trên SQL Server instance `MSI\MSSQLSERVER01`, kết nối bằng Windows Authentication. Schema dưới đây được đối chiếu bằng truy vấn metadata chỉ đọc trên `localhost\MSSQLSERVER01` ngày 2026-12-12. Độ dài NVARCHAR là số ký tự; SQL Server báo `max_length` tính theo byte.

### `roles`

| Cột | Kiểu SQL Server | Ràng buộc / ý nghĩa |
|---|---|---|
| `id` | `BIGINT IDENTITY` | Primary key |
| `name` | `NVARCHAR(30)` | NOT NULL; tên role |

### `users`

| Cột | Kiểu SQL Server | Ràng buộc / ý nghĩa |
|---|---|---|
| `id` | `BIGINT IDENTITY` | Primary key |
| `username` | `NVARCHAR(50)` | NOT NULL; unique index `idx_users_username` |
| `email` | `NVARCHAR(150)` | NOT NULL; unique index `idx_users_email` |
| `password` | `NVARCHAR(255)` | NOT NULL; mật khẩu đã BCrypt-encode |
| `full_name` | `NVARCHAR(500)` | NULL |
| `enabled` | `BIT` | NOT NULL; default `0` |
| `role_id` | `BIGINT` | NOT NULL; FK `FK_users_roles` → `roles.id` |
| `avatar_url` | `NVARCHAR(1000)` | NULL; Cloudinary `secure_url` |
| `avatar_public_id` | `NVARCHAR(255)` | NULL; Cloudinary `public_id` |

### `otp_tokens`

| Cột | Kiểu SQL Server | Ràng buộc / ý nghĩa |
|---|---|---|
| `id` | `BIGINT IDENTITY` | Primary key |
| `email` | `NVARCHAR(150)` | NOT NULL |
| `otp_hash` | `NVARCHAR(100)` | NOT NULL; OTP được BCrypt-encode |
| `type` | `NVARCHAR(30)` | NOT NULL; ví dụ `REGISTER`, `RESET_PASSWORD` |
| `expires_at` | `DATETIME2` | NOT NULL |
| `attempts` | `INT` | NOT NULL; default `0` |
| `used` | `BIT` | NOT NULL; default `0` |
| `created_at` | `DATETIME2` | NOT NULL; default `SYSDATETIME()` |

Bảng không có khóa ngoại đến `users`. Có index không unique `idx_otp_email_type` trên `(email, type)`.

### `products`

| Cột | Kiểu SQL Server | Ràng buộc / ý nghĩa |
|---|---|---|
| `id` | `BIGINT IDENTITY` | Primary key |
| `name` | `NVARCHAR(500)` | NOT NULL; có index không unique `idx_products_name` |
| `description` | `NVARCHAR(500)` | NULL |
| `price` | `DECIMAL(18,2)` | NOT NULL |
| `image_url` | `NVARCHAR(1000)` | NULL; chứa `secure_url|public_id` |
| `user_id` | `BIGINT` | NOT NULL; FK `FK_products_users` → `users.id` |
| `created_at` | `DATETIME2` | NOT NULL; default `SYSDATETIME()` |
| `is_hidden` | `BIT` | NOT NULL; default `0` |

### Quan hệ và lưu ý schema

- `User.role` là `ManyToOne` tới `Role`; về dữ liệu một Role có thể được gán cho nhiều User. Entity `Role` hiện không khai báo collection `OneToMany` ngược.
- `User.products` là `OneToMany`; `Product.user` là `ManyToOne`.
- `OtpToken` gắn với email và loại OTP, không có quan hệ JPA/FK trực tiếp đến `User`.
- Các primary key, foreign key, unique index User và index nêu trên đã được đọc từ SQL Server. Không có index cho `roles.name` trong schema đang chạy, mặc dù entity `Role.name` khai báo `unique = true`. `ddl-auto=validate` không thay thế kiểm tra unique-index này.
- `database/migrations/add_user_avatar_columns.sql` bổ sung metadata avatar; `database/migrations/add_product_hidden_flag.sql` bổ sung cờ ẩn và gán mặc định visible (`0`) cho dòng hiện có. Cả hai migration đã được người dùng phê duyệt và schema hiện tại đã có các cột tương ứng.

## DTO và validation

| DTO | Mục đích | Validation trong source |
|---|---|---|
| `RegisterDTO` | Form đăng ký | Username không rỗng, tối đa 50; email hợp lệ, tối đa 150; full name không rỗng, tối đa 500; password tối thiểu 6; confirmation không rỗng. Service so sánh hai mật khẩu. |
| `LoginDTO` | Dữ liệu đăng nhập | Username và password không rỗng; Spring Security xử lý POST `/login`. |
| `VerifyOtpDTO` | Xác minh đăng ký | Email hợp lệ; OTP đúng 6 chữ số. |
| `ForgotPasswordDTO` | Yêu cầu khôi phục | Email hợp lệ và không rỗng. |
| `ResetPasswordDTO` | Đặt mật khẩu mới | Email hợp lệ; OTP đúng 6 chữ số; password tối thiểu 6; confirmation không rỗng và được Service so sánh. |
| `UserDTO` | Form/list User | Username không rỗng, tối đa 50; email hợp lệ, tối đa 150; full name không rỗng, tối đa 500. DTO còn mang `enabled`, `roleName`, `productCount`. |
| `ProductDTO` | Form/list Product | Name không rỗng, tối đa 500; description tối đa 500; price bắt buộc, không âm, tối đa 16 chữ số nguyên và 2 chữ số thập phân. DTO còn mang ảnh upload, image URL, hidden, owner ID/username. |

## MapStruct

Hai mapper được khai báo với `componentModel = "spring"` để Spring inject chúng vào Service:

- **`UserMapper`**
  - Entity → DTO: map `role.name` sang `roleName`; bỏ qua `productCount` để `UserServiceImpl` truy vấn và gán số Product thực tế.
  - DTO → Entity: bỏ qua `role`, `products`, `password`, `avatarUrl`, `avatarPublicId`. Service phải tự quyết định role, mã hóa password và bảo toàn metadata/avatar quan hệ.
- **`ProductMapper`**
  - Entity → DTO: map `user.id`/`user.username` sang `userId`/`username`; bỏ qua `MultipartFile image`.
  - DTO → Entity: bỏ qua `user`, `createdAt`, `imageUrl`, `id`; Product service xác định owner từ phiên đăng nhập, đặt ngày tạo và cập nhật ảnh Cloudinary.

Việc bỏ qua các trường quan hệ/đặc biệt ngăn dữ liệu nhạy cảm hoặc giá trị do trình duyệt gửi tự ý ghi đè các trường mà Service quản lý.

## Repository

| Repository | Truy vấn chính |
|---|---|
| `UserRepository` | Tìm User theo username/email; kiểm tra trùng username/email; search username/email/full name có phân trang; đếm Product theo `user_id`. |
| `RoleRepository` | Tìm Role theo tên. |
| `ProductRepository` | Search name/description có phân trang và điều kiện include hidden; nạp owner cùng Product; lấy Product theo owner; đếm Product theo User và đếm sản phẩm visible. |
| `OtpTokenRepository` | Tìm OTP mới nhất theo email/type, có thể lọc chưa dùng; xóa OTP cũ theo email/type trước khi phát hành mã mới. |

## Service và nghiệp vụ

- **`AuthServiceImpl`** đăng ký tài khoản chưa kích hoạt, kiểm tra username/email, BCrypt-encode password và gán `ROLE_USER`; hỗ trợ OTP xác minh và đặt lại mật khẩu. Nếu cùng username/email là tài khoản chưa xác minh có OTP đăng ký chưa dùng, đăng ký được dùng để gửi lại mã thay vì tạo User trùng.
- **`OtpServiceImpl`** tạo mã 6 số bằng `SecureRandom`, lưu hash BCrypt, thời hạn 5 phút, giới hạn logic 5 lần xác minh và đánh dấu mã đã dùng khi hợp lệ. Tạo mã mới sẽ xóa mã cũ cùng email/type.
- **`EmailServiceImpl`** gửi OTP qua Spring Mail.
- **`UserServiceImpl`** tìm kiếm/phân trang, CRUD, kiểm tra trùng username/email, mã hóa mật khẩu mặc định cấu hình cho User được Admin tạo, chọn role và đếm Product. Không xóa User còn Product.
- **`ProductServiceImpl`** xử lý CRUD, search, phân trang, upload ảnh, owner và quyền quản lý. Product mới luôn lấy owner từ `SecurityContext`, không tin `userId` từ trình duyệt. User chỉ được sửa/xóa Product của mình; Admin có thể quản lý mọi Product.
- **`CloudinaryServiceImpl`** upload ảnh vào folder chỉ định, trả `secure_url`/`public_id`, xóa asset; Product dùng `shop/products`.
- **`ProfileAvatarServiceImpl`** quản lý avatar của username đã xác thực, dùng folder `shop/avatars`, cập nhật SQL sau khi upload mới thành công rồi mới xóa ảnh cũ.

## Authentication, OTP và Spring Security

### Đăng ký và xác minh

1. `/register` nhận `RegisterDTO`, Jakarta Validation kiểm tra form; Service chuẩn hóa username/email và kiểm tra trùng.
2. Password được encode bằng `BCryptPasswordEncoder`, tài khoản mới có `enabled=false` và `ROLE_USER`.
3. OTP REGISTER được tạo/gửi qua email. OTP được lưu dạng hash, hết hạn sau 5 phút; người dùng nhập đúng sáu chữ số để kích hoạt tài khoản.
4. `/resend-register-otp` tạo mã mới và thay mã cũ cho email/type đó.

### Đăng nhập, đăng xuất, quên mật khẩu

- Đăng nhập xử lý bằng form login của Spring Security tại POST `/login`; `CustomUserDetailsService` tìm theo username và trả `CustomUserDetails`. Tài khoản chưa enabled được chuyển về `/login?unverified=true`.
- Authentication được lưu bằng HTTP Session. `maximumSessions(1)` giới hạn một session đồng thời; `maxSessionsPreventsLogin(false)` cho phép phiên đăng nhập mới thay thế phiên cũ.
- POST `/logout` vô hiệu hóa session và xóa cookie `JSESSIONID`.
- Forgot password trả thông báo chung để không tiết lộ việc email có tài khoản hay không. Nếu email tồn tại thì phát hành OTP `RESET_PASSWORD`; chỉ sau OTP hợp lệ mới cập nhật password BCrypt.

### Các cấu hình bảo mật

- `PasswordEncoder`: `BCryptPasswordEncoder`.
- `ROLE_USER` và `ROLE_ADMIN` lấy từ `roles`; database đang có cả hai role.
- `/users/**` và `/products/admin/**` yêu cầu Admin; `/products/**` còn lại yêu cầu đăng nhập.
- CSRF vẫn bật. Các form POST Thymeleaf gửi CSRF token; avatar fetch gửi token qua header được cấu hình.
- Profile/avatar xác định chủ thể từ Authentication hiện tại; không nhận `userId` để chọn tài khoản cần sửa.
- OTP sai làm tăng `attempts` trong code trước khi ném exception. Do method xác minh có `@Transactional` và exception là unchecked, transaction có thể rollback lần tăng này; giới hạn thử thực tế chưa được chứng minh bởi test hiện tại, không nên xem đó là cơ chế khóa OTP đã được xác nhận.

## Quản lý User

Chỉ Admin truy cập `/users`. Danh sách hỗ trợ search username, email hoặc full name, phân trang mặc định 10 dòng, hiển thị role, trạng thái và số Product. Admin có thể tạo, sửa role/trạng thái và xóa User.

Username/email được chuẩn hóa và kiểm tra tồn tại trước khi lưu. User do Admin tạo nhận password từ cấu hình `DEFAULT_PASSWORD`, lưu dưới dạng BCrypt; đây không phải password do form User nhập. Hãy đặt `DEFAULT_PASSWORD` mạnh trong `.env`; project chưa có cơ chế bắt buộc đổi password ngay lần đăng nhập đầu tiên. User còn Product không thể bị xóa.

## Quản lý Product

User đã đăng nhập có thể xem danh sách Product visible, tạo Product và quản lý sản phẩm của mình. Admin xem cả visible và hidden, có thể ẩn/hiện bất kỳ sản phẩm nào. Sản phẩm hidden không xuất hiện trong tìm kiếm/list User thường; truy cập trực tiếp trang sửa cũng bị từ chối dưới dạng 404.

Danh sách hỗ trợ tìm kiếm theo name/description và pagination mặc định 10 dòng. Giá là `DECIMAL(18,2)`. Product thuộc User lấy từ Authentication hiện tại. Ảnh Product được đưa lên Cloudinary folder `shop/products`; `image_url` lưu `secure_url|public_id` để có thể xóa asset.

Product image backend kiểm tra file rỗng, kích thước tối đa 10 MB và MIME bắt đầu bằng `image/`; code hiện chưa xác minh magic bytes cho ảnh Product. Phía trình duyệt có preview, hiển thị tên/kích thước, kiểm tra MIME và giới hạn dung lượng.

## Profile và Cloudinary

`/profile` hiển thị username, email, full name, role, trạng thái và avatar của tài khoản hiện tại. Không có form sửa các trường profile khác.

Avatar hỗ trợ JPG/JPEG, PNG và WEBP; backend kiểm tra MIME cho phép, chữ ký file và giới hạn 10 MB. Chọn ảnh chỉ hiển thị preview; upload chỉ bắt đầu khi bấm **Lưu ảnh**. User có thể hủy preview hoặc xóa avatar. Avatar lưu riêng `avatar_url` và `avatar_public_id` trong `users`; thay ảnh upload mới và cập nhật DB trước, sau đó mới xóa asset cũ. Cloudinary là nơi lưu file ảnh, SQL Server chỉ lưu metadata.

`CloudinaryConfig` đọc `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`. Kết nối Cloudinary thật đã được xác nhận bằng probe upload/xóa qua `CloudinaryServiceImpl`; xem phạm vi và giới hạn xác nhận ở phần kiểm thử.

## Spring Mail và OTP

SMTP đọc `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`; cấu hình mặc định dùng Gmail SMTP cổng 587 với STARTTLS. Không commit credential. OTP REGISTER và RESET_PASSWORD phân biệt theo `type`; mã 6 số sinh bằng `SecureRandom`, lưu BCrypt hash, sống 5 phút, tối đa 5 lần thử theo logic Service. OTP thành công được đánh dấu used, còn yêu cầu mã mới thay token cùng email/type cũ.

SMTP thật đã được xác nhận bằng một email OTP thử nghiệm gửi qua `EmailServiceImpl`. Đây không phải kiểm thử end-to-end đăng ký hoặc xác minh OTP. Test unit mock `EmailService`; test profile cấu hình một mail host cục bộ.

## Controller và URL

| Controller / handler | HTTP và URL | Quyền | View / kết quả |
|---|---|---|---|
| `HomeController` | `GET /` | Public | `home` |
| `AuthController` | `GET /login` | Public | `auth/login` |
| Spring Security form login | `POST /login` | Public | Xác thực, redirect dashboard hoặc login error |
| `AuthController` | `GET /register`, `POST /register` | Public | `auth/register`, sau đăng ký redirect `/verify-otp` |
| `AuthController` | `GET /verify-otp`, `POST /verify-otp` | Public | `auth/verify-otp`, sau thành công redirect `/login` |
| `AuthController` | `POST /resend-register-otp` | Public | Redirect `/verify-otp` |
| `AuthController` | `GET /forgot-password`, `POST /forgot-password` | Public | `auth/forgot-password`, sau yêu cầu redirect `/reset-password` |
| `AuthController` | `GET /reset-password`, `POST /reset-password` | Public | `auth/reset-password`, sau thành công redirect `/login` |
| Spring Security logout | `POST /logout` | Session/CSRF | Vô hiệu session, redirect `/login?logout=true` |
| `UserController` | `GET /users`, `GET /users/create`, `POST /users/create`, `GET /users/edit/{id}`, `POST /users/edit/{id}`, `POST /users/delete/{id}` | Admin | `users/list`, `users/form`, redirect sau thao tác |
| `ProductController` | `GET /products`, `GET /products/create`, `POST /products/create`, `GET /products/edit/{id}`, `POST /products/edit/{id}`, `POST /products/delete/{id}` | Authenticated; sửa/xóa owner hoặc Admin | `products/list`, `products/form`, redirect sau thao tác |
| `ProductController` | `POST /products/admin/{id}/visibility` | Admin | Hide/restore rồi redirect `/products` |
| `ProfileController` | `GET /profile` | Authenticated | `profile/profile` |
| `ProfileAvatarController` | `POST /profile/avatar`, `DELETE /profile/avatar` | Authenticated, chỉ avatar của mình | JSON `ProfileAvatarResponse` |
| `ErrorController` | `/error` | Error dispatch | `error` |
| `ProductUploadExceptionHandler` | Upload vượt giới hạn | Dựa trên request gốc | Redirect về Product form hoặc JSON lỗi avatar |

`AuthController` xử lý trang login GET; việc xác thực POST login và logout thuộc Spring Security filter chain.

## Giao diện Thymeleaf

Các view hiện có:

| View | Nội dung |
|---|---|
| `layouts/layout.html` | Layout chung, CSS, header/footer fragment, success/error alert |
| `fragments/header.html`, `fragments/footer.html` | Điều hướng, username/avatar, logout và copyright; Users chỉ hiện với Admin |
| `home.html` | Dashboard và thống kê thực tế |
| `auth/login.html`, `register.html`, `verify-otp.html`, `forgot-password.html`, `reset-password.html` | Xác thực, đăng ký và OTP |
| `users/list.html`, `users/form.html` | CRUD/search/pagination User |
| `products/list.html`, `products/form.html` | CRUD/search/pagination Product, trạng thái hidden và upload preview |
| `profile/profile.html` | Thông tin profile và avatar |
| `error.html` | Trang lỗi có status và liên kết về dashboard |

Template dùng Thymeleaf form binding (`th:object`, `th:field`, `th:errors`), Spring Security extras cho nội dung theo role và CSRF token cho thao tác POST. JavaScript `otp-input.js` hỗ trợ nhập/paste sáu chữ số; `product-image-preview.js` xử lý preview Product; `profile-avatar.js` xử lý preview/lưu/xóa avatar.

`static/css/app.css` dùng CSS variables chung, responsive và theme Black – Fire Red – Purple Neon. Không dùng Bootstrap.

## Cấu hình môi trường và chạy

### Yêu cầu

- Windows 11 và Eclipse Temurin JDK 17.0.21 (đã xác nhận trên workspace).
- Dùng Maven Wrapper đi kèm; không cần cài hoặc dùng Maven toàn cục.
- SQL Server instance `MSI\MSSQLSERVER01`, database `webst3`, Windows Authentication.
- Mail SMTP và Cloudinary credential chỉ cần điền nếu muốn dùng dịch vụ thật.

### Cấu hình `.env`

Tạo `.env` cạnh `pom.xml`:

```bat
copy .env.example .env
```

`application.properties` nạp `.env` theo dạng properties và đọc các biến:

| Biến | Mục đích |
|---|---|
| `DB_URL` | JDBC URL SQL Server; dùng `integratedSecurity=true`, không có DB username/password |
| `SERVER_PORT` | Cổng web |
| `DDL_AUTO` | Mặc định `validate`; giữ `validate` cho database ứng dụng |
| `SHOW_SQL` | Bật/tắt log SQL |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | SMTP |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Cloudinary |
| `DEFAULT_PASSWORD` | Password ban đầu cho User do Admin tạo; đặt giá trị mạnh, không commit `.env` |

`.gitignore` loại `.env` khỏi Git. `.env.example` là mẫu và không chứa credential dịch vụ thật. File `.vscode/launch.json` trong workspace nạp `.env` và nối thư mục Microsoft JDBC Authentication DLL vào `PATH`; `.vscode/` cũng bị ignore bởi `.gitignore`, nên launch config cục bộ không tự được chia sẻ qua Git.

SQL Server JDBC URL mẫu:

```properties
jdbc:sqlserver://localhost;instanceName=MSSQLSERVER01;databaseName=webst3;encrypt=true;trustServerCertificate=true;integratedSecurity=true
```

Không khai báo `DB_USERNAME`/`DB_PASSWORD`, không dùng SQL Server Authentication hoặc tài khoản `sa`. JDBC Windows Authentication cần Microsoft Authentication DLL tương thích với phiên bản/kiến trúc driver và JDK. Launch config hiện trỏ tới thư mục `mssql-jdbc_auth` phiên bản 13.6.2 x64 trong Maven cache. Nếu chạy Maven từ terminal thay vì VS Code launch, DLL cũng phải nằm trong `PATH` của terminal.

Ứng dụng chính dùng `spring.jpa.hibernate.ddl-auto=validate`, `open-in-view=false`; file test riêng dùng H2 với `create-drop`. Không đổi sang `create`, `update` hoặc `create-drop` cho database `webst3`.

### Lệnh

```powershell
java -version
.\mvnw.cmd -v
.\mvnw.cmd clean test package
.\mvnw.cmd spring-boot:run
```

Mở `http://localhost:8080`. Trong VS Code có thể chọn cấu hình `Spring Boot-Vidu3Application<com.example-vidu3>` trong Run and Debug và nhấn F5/Ctrl+F5.

## Cấp quyền Admin cho tài khoản đã xác minh

Đăng ký qua giao diện, xác minh OTP để tài khoản có `enabled=1`, rồi chạy SQL dưới đây bằng Windows Authentication trong database `webst3`. Thay placeholder bằng username đã xác minh. Script chỉ cập nhật `role_id`, không đặt password hay sửa dữ liệu khác; script sẽ dừng nếu thiếu role/tài khoản hoặc có số dòng cập nhật khác 1.

```sql
DECLARE @username NVARCHAR(50) = N'REPLACE_WITH_VERIFIED_USERNAME';

IF (SELECT COUNT(*) FROM dbo.roles WHERE name = N'ROLE_ADMIN') <> 1
BEGIN
    THROW 50001, 'Expected exactly one ROLE_ADMIN role.', 1;
END;

IF NOT EXISTS (
    SELECT 1 FROM dbo.users
    WHERE username = @username AND enabled = 1
)
BEGIN
    THROW 50002, 'Verified user was not found.', 1;
END;

UPDATE dbo.users
SET role_id = (SELECT id FROM dbo.roles WHERE name = N'ROLE_ADMIN')
WHERE username = @username AND enabled = 1;

IF @@ROWCOUNT <> 1
BEGIN
    THROW 50003, 'Expected exactly one user to be updated.', 1;
END;

SELECT u.username, u.enabled, r.name AS role_name
FROM dbo.users u
JOIN dbo.roles r ON r.id = u.role_id
WHERE u.username = @username;
```

Đăng xuất và đăng nhập lại để nạp quyền mới vào session. Không lưu password plaintext trong SQL.

## Kiểm thử và trạng thái xác nhận

### Test source

Project hiện có **27 phương thức `@Test`**, được tổ chức trong 4 lớp kiểm thử:

| Lớp kiểm thử | Số phương thức `@Test` | Nội dung |
|---|---:|---|
| `OtpServiceTests` | 5 | Kiểm thử nghiệp vụ OTP |
| `AuthServiceTests` | 4 | Kiểm thử nghiệp vụ đăng ký và xác thực |
| `SecurityMockMvcTests` | 17 | Kiểm thử Controller, HTTP và Spring Security |
| `Vidu3ApplicationTests` | 1 | Kiểm tra Spring Application Context |
| **Tổng cộng** | **27** | |

Test profile sử dụng H2 in-memory với cấu hình `MODE=MSSQLServer` và `ddl-auto=create-drop`. H2 chỉ dùng cho kiểm thử tự động, không thay thế SQL Server trong môi trường chạy thực tế. Trong `SecurityMockMvcTests`, Cloudinary được thay bằng mock; các test này không được tính là kiểm thử Cloudinary thật.

### Build và kiểm thử tự động

Kết quả được xác nhận ngày **12/12/2026** trong workspace VS Code hiện tại bằng lệnh:

```powershell
.\mvnw.cmd clean test package
```

| Hạng mục | Kết quả |
|---|---|
| Java | PASS — Eclipse Temurin 17.0.21 |
| Maven Wrapper | PASS — Maven 3.10.3 |
| Dependency resolution | PASS — `.\mvnw.cmd dependency:tree` |
| Compile | PASS |
| Unit và integration tests | PASS — 27 test |
| Test failures / errors / skipped | 0 / 0 / 0 |
| Maven package | PASS |
| Process exit code | 0 |
| Build result | `BUILD SUCCESS` |

JAR được tạo tại `target/vidu3-0.0.1-SNAPSHOT.jar`.

### SQL Server thật

**Kết quả: PASS trong phạm vi kết nối và truy vấn metadata chỉ đọc.** Đã xác nhận kết nối JDBC đến SQL Server bằng Windows Authentication và đọc metadata schema của database `webst3` trên instance `MSI\MSSQLSERVER01`.

Chưa có automated SQL Server integration test trong `src/test`. Kết quả này không đồng nghĩa toàn bộ nghiệp vụ CRUD đã được kiểm thử tự động trên SQL Server.

### SMTP thật

**Kết quả: PASS.** Đã gửi thành công một email OTP thử nghiệm qua tài khoản SMTP thật bằng `EmailServiceImpl`. Việc gửi email được kiểm tra trực tiếp ở tầng Service. Không tạo tài khoản mới và không ghi dữ liệu vào SQL Server trong lần thử nghiệm này.

Kết quả xác nhận Spring Mail và SMTP thật hoạt động với cấu hình đã cung cấp; chưa xác nhận end-to-end toàn bộ quy trình Register hoặc Forgot Password.

### Cloudinary thật

**Kết quả: PASS.** Đã kiểm thử trực tiếp `CloudinaryServiceImpl` với tài khoản Cloudinary thật:

- Upload ảnh thử nghiệm vào `shop/products` và `shop/avatars`.
- Nhận thông tin ảnh từ Cloudinary.
- Xóa các ảnh thử nghiệm; không giữ lại asset sau khi kiểm tra.

Các thao tác dùng Cloudinary SDK và dịch vụ thật, không dùng mock. Kết quả xác nhận upload/xóa ảnh ở tầng Service; chưa xác nhận end-to-end giao diện, cập nhật metadata vào SQL Server và hiển thị lại ảnh.

### Tổng hợp kết quả

| Hạng mục | Trạng thái | Phạm vi xác nhận |
|---|---|---|
| Java 17.0.21 | PASS | Kiểm tra môi trường |
| Maven Wrapper 3.10.3 | PASS | Kiểm tra môi trường |
| Dependency resolution | PASS | Maven dependency tree |
| Compile | PASS | Maven build |
| OTP tests | PASS | 5 test |
| Authentication tests | PASS | 4 test |
| MockMvc/Security | PASS | 17 test |
| Application Context | PASS | 1 test |
| Tổng test tự động | PASS | 27 test, 0 failure, 0 error, 0 skipped |
| SQL Server Windows Authentication | PASS | Kết nối JDBC và truy vấn metadata schema chỉ đọc |
| SMTP thật | PASS | Gửi email OTP thử nghiệm qua `EmailServiceImpl` |
| Cloudinary thật | PASS | Upload và xóa ảnh thử nghiệm |
| Maven package | PASS | Tạo JAR thành công |

### Phạm vi và giới hạn kiểm thử

- Kết nối SQL Server và đọc metadata không đồng nghĩa đã kiểm thử toàn bộ CRUD trên SQL Server bằng automated integration test.
- Gửi OTP thử nghiệm ở tầng `EmailService` không đồng nghĩa đã kiểm thử end-to-end toàn bộ quy trình đăng ký và khôi phục mật khẩu.
- Upload/xóa ảnh ở tầng `CloudinaryService` không đồng nghĩa đã kiểm thử end-to-end giao diện, cập nhật database và hiển thị ảnh.
- Các bài `SecurityMockMvc` dùng Cloudinary mock, không thay thế kiểm thử Cloudinary thật.

Do đó, các luồng end-to-end kết hợp giao diện, SQL Server và dịch vụ bên ngoài vẫn cần được kiểm tra riêng trước khi kết luận toàn bộ hệ thống đã được nghiệm thu.

### Cấu hình môi trường kiểm thử trong VS Code

Trong workspace hiện tại, `.vscode/settings.json` tắt Java Language Server auto-build để tránh ghi đè output biên dịch trong quá trình Maven chạy clean, test và package. Sau khi áp dụng cấu hình này, `.\mvnw.cmd clean test package` đã chạy thành công trực tiếp trong workspace với exit code 0 và 27 test pass.

Cấu hình `.vscode/` là cục bộ và bị `.gitignore` loại khỏi Git. Khi chuyển project sang máy hoặc workspace khác, hãy kiểm tra cấu hình Java Language Server nếu gặp lại tình trạng output biên dịch bị ghi đè.

### Kết luận

Project đã build, chạy thành công 27 bài kiểm thử tự động và đóng gói JAR trên Java 17.0.21. Kết nối SQL Server, gửi email OTP qua SMTP thật và upload/xóa ảnh qua Cloudinary thật đã được xác nhận trong phạm vi nêu trên; các giới hạn kiểm thử end-to-end được ghi riêng.

## Kết quả giao diện và minh họa hệ thống

Các vị trí dưới đây dành cho ảnh chụp thực tế từ ứng dụng. Chưa có ảnh được thêm vào repository; hãy đặt ảnh chụp của project trong `screenshots/` rồi thay comment tương ứng bằng ảnh và chú thích. Không sử dụng ảnh minh họa từ tài liệu PDF.

### 1. Authentication

<!--Form đăng ký tài khoản IOTSTAR SHOP. -->
![alt text](images/image.png)
<!-- OTP xác minh tài khoản gửi qua email. -->
![alt text](images/image-1.png)
<!-- Màn hình đăng nhập vào hệ thống. -->
![alt text](images/image-2.png)
<!-- Màn hình yêu cầu OTP để khôi phục mật khẩu. -->
![alt text](images/image-3.png)

### 2. Dashboard

<!-- Bảng điều khiển hiển thị tổng số User và Product. -->
![alt text](images/image-4.png)

### 3. Product Management

<!-- Trang danh sách Product với chức năng tìm kiếm và phân trang. -->
![alt text](images/image-5.png)

### 4. Product Form

<!-- Form nhập thông tin khi tạo mới hoặc cập nhật Product. -->
![alt text](images/image-6.png)

<!-- Form sản phẩm hiển thị ảnh đã tải lên qua Cloudinary. -->
![alt text](images/image-7.png)
![alt text](images/image-8.png)

### 5. User Management

<!-- Trang quản lý User, thể hiện role của tài khoản Admin. -->
![alt text](images/image-9.png)

## Tài khoản test
phat MK:123456789
user MK:123456789