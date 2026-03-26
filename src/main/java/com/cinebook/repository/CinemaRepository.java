package com.cinebook.repository;

import com.cinebook.model.entity.Cinema;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository cho bảng Cinemas - Truy vấn rạp phim
 */
@Repository
public interface CinemaRepository extends JpaRepository<Cinema, Long> {

    // Lấy danh sách rạp đang hoạt động
    List<Cinema> findByIsActiveTrue();

    // Tìm rạp theo thành phố
    List<Cinema> findByCity(String city);
}
