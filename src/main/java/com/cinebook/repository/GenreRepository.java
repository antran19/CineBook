package com.cinebook.repository;

import com.cinebook.model.entity.Genre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository cho bảng Genres - Truy vấn thể loại phim
 */
@Repository
public interface GenreRepository extends JpaRepository<Genre, Long> {

    // Tìm thể loại theo tên
    Optional<Genre> findByName(String name);

    // Kiểm tra thể loại đã tồn tại chưa
    boolean existsByName(String name);
}
