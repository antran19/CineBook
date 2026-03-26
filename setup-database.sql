-- =============================================
-- Script tạo Database cho CineBook
-- Chạy script này trong SQL Server Management Studio (SSMS)
-- hoặc dùng lệnh: sqlcmd -S localhost -i setup-database.sql
-- =============================================

-- Bước 1: Tạo database
IF NOT EXISTS (SELECT * FROM sys.databases WHERE name = 'cinebook_db')
BEGIN
    CREATE DATABASE cinebook_db;
    PRINT N'✅ Đã tạo database cinebook_db';
END
ELSE
BEGIN
    PRINT N'ℹ️ Database cinebook_db đã tồn tại';
END
GO

-- Bước 2: Chuyển sang database vừa tạo
USE cinebook_db;
GO

PRINT N'✅ Database đã sẵn sàng! Các bảng sẽ được Spring Boot tự tạo khi chạy.';
PRINT N'';
PRINT N'Tiếp theo, hãy cập nhật file application.properties:';
PRINT N'  spring.datasource.username=sa';
PRINT N'  spring.datasource.password=<mật khẩu SA của bạn>';
GO
