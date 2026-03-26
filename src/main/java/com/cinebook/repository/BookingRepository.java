package com.cinebook.repository;

import com.cinebook.model.entity.Booking;
import com.cinebook.model.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository cho bảng Bookings - Truy vấn đơn đặt vé
 */
@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    // Tìm đơn đặt vé theo mã booking
    Optional<Booking> findByBookingCode(String bookingCode);

    // Lấy danh sách đơn đặt vé của 1 user (mới nhất trước)
    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

    // Lấy đơn đặt vé theo trạng thái
    List<Booking> findByStatus(BookingStatus status);

    // Tìm các đơn PENDING đã hết hạn (để tự động hủy)
    @Query("SELECT b FROM Booking b " +
           "WHERE b.status = 'PENDING' " +
           "AND b.expiredAt < :now")
    List<Booking> findExpiredBookings(@Param("now") LocalDateTime now);

    // Đếm tổng doanh thu trong 1 khoảng thời gian
    @Query("SELECT COALESCE(SUM(b.finalAmount), 0) FROM Booking b " +
           "WHERE b.paymentStatus = 'PAID' " +
           "AND b.createdAt BETWEEN :start AND :end")
    Long calculateRevenue(@Param("start") LocalDateTime start,
                          @Param("end") LocalDateTime end);

    // Top 5 phim bán chạy nhất (theo số vé)
    @Query("SELECT b.showtime.movie.title, COUNT(b) " +
           "FROM Booking b WHERE b.paymentStatus = 'PAID' " +
           "GROUP BY b.showtime.movie.title " +
           "ORDER BY COUNT(b) DESC")
    List<Object[]> findTopMovies();

    // Đếm số ghế đã đặt cho 1 suất chiếu (CONFIRMED + PENDING + PENDING_VERIFICATION)
    @Query("SELECT COUNT(bs) FROM BookingSeat bs " +
           "JOIN Booking b ON bs.booking.id = b.id " +
           "WHERE b.showtime.id = :showtimeId " +
           "AND b.status IN ('CONFIRMED', 'PENDING', 'PENDING_VERIFICATION')")
    long countBookedSeats(@Param("showtimeId") Long showtimeId);
}
