---
description: Hướng dẫn chạy dự án CineBook
---

# 🎬 Hướng dẫn chạy dự án CineBook

## Yêu cầu hệ thống

| Phần mềm | Phiên bản | Ghi chú |
|----------|-----------|---------|
| **Java JDK** | 17+ | Bắt buộc |
| **Maven** | 3.9+ | Build tool |
| **SQL Server** | 2019+ | Database |

## Bước 1: Cấu hình Database

Mở file `src/main/resources/application.properties` và kiểm tra:

```properties
spring.datasource.url=jdbc:sqlserver://localhost:1433;databaseName=cinebook_db;encrypt=false;trustServerCertificate=true
spring.datasource.username=sa
spring.datasource.password=<mật khẩu SQL Server của bạn>
spring.jpa.hibernate.ddl-auto=update
```

> **Lưu ý**: Phải tạo database `cinebook_db` trước trong SQL Server Management Studio (SSMS):
> ```sql
> CREATE DATABASE cinebook_db;
> ```

## Bước 2: Chạy dự án

### Cách 1: Dùng Terminal (được recommend)

```powershell
cd c:\FPT\rapphimcgv
mvn spring-boot:run
```

> Nếu `mvn` không nhận, thêm đường dẫn Maven:
> ```powershell
> $env:PATH = "c:\FPT\tools\apache-maven-3.9.6\bin;$env:PATH"
> mvn spring-boot:run
> ```

### Cách 2: Dùng IntelliJ IDEA
1. **Import Project**: File → Open → chọn thư mục `c:\FPT\rapphimcgv`
2. **Chờ Maven index**: IntelliJ sẽ tự download dependencies
3. **Chạy**: Tìm file `CineBookApplication.java` → Click nút ▶️ Run

### Cách 3: Dùng VS Code
1. Cài extension **Spring Boot Extension Pack**
2. Mở thư mục project
3. Click nút **Spring Boot Dashboard** → Run

## Bước 3: Truy cập

Sau khi chạy thành công (thấy dòng `Started CineBookApplication`):

| URL | Trang |
|-----|-------|
| http://localhost:8080 | 🏠 Trang chủ |
| http://localhost:8080/movies | 🎬 Danh sách phim |
| http://localhost:8080/auth/login | 🔐 Đăng nhập |
| http://localhost:8080/admin/dashboard | 👑 Admin Panel |
| http://localhost:8080/staff/check-in | ✅ Staff Check-in |

## Tài khoản mẫu

| Username | Password | Quyền |
|----------|----------|-------|
| `admin` | `admin123` | ADMIN (toàn quyền) |
| `nguyenvana` | `123456` | USER (khách hàng) |
| `quanly` | `manager123` | MANAGER (quản lý rạp) |
| `nhanvien` | `staff123` | STAFF (nhân viên soát vé) |

## Dừng server

```powershell
# Tắt server Java
Get-Process -Name java | Stop-Process -Force
```

## Reset Database (khi cần tạo lại dữ liệu)

1. Đổi `application.properties`:
   ```properties
   spring.jpa.hibernate.ddl-auto=create-drop
   ```
2. Chạy lại server → tất cả dữ liệu sẽ được tạo mới
3. **QUAN TRỌNG**: Sau khi chạy xong, đổi lại thành `update`:
   ```properties
   spring.jpa.hibernate.ddl-auto=update
   ```

## Lỗi thường gặp

| Lỗi | Nguyên nhân | Cách fix |
|-----|-------------|----------|
| `Connection refused` | SQL Server chưa chạy | Mở SQL Server Configuration Manager → Start service |
| `Login failed for user 'sa'` | Sai password | Kiểm tra password trong `application.properties` |
| `Port 8080 already in use` | Có server khác đang chạy | `Get-Process -Name java \| Stop-Process -Force` |
| `mvn not recognized` | Chưa cài Maven hoặc chưa set PATH | Thêm Maven vào PATH hoặc dùng full path |
