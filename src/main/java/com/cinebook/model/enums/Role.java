package com.cinebook.model.enums;

/**
 * Phân quyền hệ thống CineBook (theo chuẩn doanh nghiệp lớn)
 * 
 * Mô hình 4 cấp (giống CGV, Lotte Cinema, Galaxy Cinema):
 * 
 *   ADMIN    → Quản trị toàn hệ thống (Trụ sở chính)
 *   MANAGER  → Quản lý 1 rạp cụ thể (Chi nhánh)
 *   STAFF    → Nhân viên bán vé / soát vé
 *   USER     → Khách hàng đặt vé online
 */
public enum Role {
    USER,       // Khách hàng - đặt vé online, xem phim, đánh giá
    STAFF,      // Nhân viên - bán vé tại quầy, soát vé, xem suất chiếu
    MANAGER,    // Quản lý rạp - quản lý suất chiếu + nhân viên + doanh thu rạp mình
    ADMIN       // Quản trị viên - toàn quyền hệ thống (CRUD phim, rạp, giá vé...)
}
