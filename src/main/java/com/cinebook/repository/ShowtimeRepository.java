package com.cinebook.repository;

import com.cinebook.model.entity.Showtime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository cho bảng Showtimes - Truy vấn suất chiếu
 */
@Repository
public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

    // Lấy suất chiếu của 1 phim tại 1 rạp, trong 1 ngày cụ thể
    @Query("SELECT st FROM Showtime st " +
           "WHERE st.movie.id = :movieId " +
           "AND st.screen.cinema.id = :cinemaId " +
           "AND CAST(st.startTime AS date) = :date " +
           "AND st.isActive = true " +
           "ORDER BY st.startTime")
    List<Showtime> findByMovieAndCinemaAndDate(
            @Param("movieId") Long movieId,
            @Param("cinemaId") Long cinemaId,
            @Param("date") LocalDate date);

    // Lấy tất cả suất chiếu của 1 phim trong tương lai
    @Query("SELECT st FROM Showtime st " +
           "WHERE st.movie.id = :movieId " +
           "AND st.startTime > :now " +
           "AND st.isActive = true " +
           "ORDER BY st.startTime")
    List<Showtime> findUpcomingByMovieId(
            @Param("movieId") Long movieId,
            @Param("now") LocalDateTime now);

    // Lấy suất chiếu của 1 phòng chiếu trong 1 ngày (để kiểm tra trùng lịch)
    List<Showtime> findByScreenIdAndStartTimeBetween(
            Long screenId, LocalDateTime start, LocalDateTime end);
}
