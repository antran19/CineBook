package com.cinebook.repository;

import com.cinebook.model.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository cho bảng Seats - Truy vấn ghế ngồi
 */
@Repository
public interface SeatRepository extends JpaRepository<Seat, Long> {

    // Lấy tất cả ghế trong 1 phòng chiếu, sắp xếp theo hàng + số ghế
    List<Seat> findByScreenIdAndIsActiveTrueOrderByRowNameAscSeatNumberAsc(Long screenId);

    /**
     * Lấy danh sách ghế đã được đặt cho 1 suất chiếu
     * 
     * Truy vấn JPQL: JOIN bảng booking_seats và bookings
     * để tìm ghế nào đã có trong đơn đặt vé CONFIRMED hoặc PENDING
     */
    @Query("SELECT s FROM Seat s " +
           "JOIN BookingSeat bs ON bs.seat.id = s.id " +
           "JOIN Booking b ON bs.booking.id = b.id " +
           "WHERE b.showtime.id = :showtimeId " +
           "AND b.status IN ('CONFIRMED', 'PENDING')")
    List<Seat> findBookedSeatsByShowtimeId(@Param("showtimeId") Long showtimeId);

    // Đếm tổng số ghế trong 1 phòng chiếu
    long countByScreenId(Long screenId);
}
