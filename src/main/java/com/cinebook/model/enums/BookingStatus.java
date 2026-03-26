package com.cinebook.model.enums;

public enum BookingStatus {
    PENDING,                // Đang chờ thanh toán
    PENDING_VERIFICATION,   // Đã chuyển khoản, chờ Admin/Staff xác nhận đã nhận tiền
    CONFIRMED,              // Đã xác nhận (đã nhận tiền thành công)
    PRE_BOOKED,             // Đặt trước (phim sắp chiếu)
    CANCELLED,              // Đã hủy
    EXPIRED,                // Hết hạn thanh toán
    USED                    // Đã sử dụng (nhân viên soát vé)
}
