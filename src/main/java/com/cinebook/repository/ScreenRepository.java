package com.cinebook.repository;

import com.cinebook.model.entity.Screen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository cho bảng Screens - Truy vấn phòng chiếu
 */
@Repository
public interface ScreenRepository extends JpaRepository<Screen, Long> {

    // Lấy danh sách phòng chiếu của 1 rạp
    List<Screen> findByCinemaId(Long cinemaId);
}
