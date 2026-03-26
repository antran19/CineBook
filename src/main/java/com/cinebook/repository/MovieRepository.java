package com.cinebook.repository;

import com.cinebook.model.entity.Movie;
import com.cinebook.model.enums.MovieStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository cho bảng Movies - Truy vấn phim
 */
@Repository
public interface MovieRepository extends JpaRepository<Movie, Long> {

    // Tìm phim theo trạng thái (đang chiếu, sắp chiếu...)
    List<Movie> findByStatus(MovieStatus status);

    // Tìm phim đang chiếu, có phân trang
    Page<Movie> findByStatus(MovieStatus status, Pageable pageable);

    // Tìm phim theo tên (tìm gần đúng, không phân biệt hoa/thường)
    // VD: tìm "avenger" sẽ ra "Avengers: Endgame"
    @Query("SELECT m FROM Movie m WHERE LOWER(m.title) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Movie> searchByTitle(@Param("keyword") String keyword);

    // Tìm kiếm nâng cao: tìm theo tên VN, tên EN, đạo diễn, diễn viên
    @Query("SELECT DISTINCT m FROM Movie m WHERE " +
           "LOWER(m.title) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(m.titleEn) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(m.director) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(m.actors) LIKE LOWER(CONCAT('%', :q, '%'))")
    List<Movie> searchAll(@Param("q") String query);

    // Tìm phim theo thể loại
    @Query("SELECT m FROM Movie m JOIN m.genres g WHERE g.id = :genreId")
    List<Movie> findByGenreId(@Param("genreId") Long genreId);

    // Lấy top phim có điểm đánh giá cao nhất
    List<Movie> findTop10ByStatusOrderByRatingDesc(MovieStatus status);
}
