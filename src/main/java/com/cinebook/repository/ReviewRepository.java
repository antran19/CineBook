package com.cinebook.repository;

import com.cinebook.model.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository cho bảng Reviews - Truy vấn đánh giá phim
 */
@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    // Lấy đánh giá của 1 phim (mới nhất trước)
    List<Review> findByMovieIdOrderByCreatedAtDesc(Long movieId);

    // Tính điểm đánh giá trung bình của 1 phim
    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM Review r WHERE r.movie.id = :movieId")
    Double calculateAverageRating(@Param("movieId") Long movieId);

    // Kiểm tra user đã đánh giá phim này chưa (mỗi user chỉ đánh giá 1 lần)
    boolean existsByUserIdAndMovieId(Long userId, Long movieId);
}
