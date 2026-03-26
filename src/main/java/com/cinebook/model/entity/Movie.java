package com.cinebook.model.entity;

import com.cinebook.model.enums.AgeRating;
import com.cinebook.model.enums.MovieStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Entity Movie - Bảng phim
 * 
 * Mỗi phim có thể thuộc nhiều thể loại (genres), có nhiều suất chiếu (showtimes),
 * và được nhiều người đánh giá (reviews).
 * 
 * Quan hệ:
 * - Movie >--< Genre    (Nhiều-Nhiều qua bảng trung gian movie_genres)
 * - Movie ---< Showtime  (Một-Nhiều: 1 phim có nhiều suất chiếu)
 * - Movie ---< Review    (Một-Nhiều: 1 phim có nhiều đánh giá)
 */
@Entity
@Table(name = "movies")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Movie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Tên phim tiếng Việt
    @Column(nullable = false, columnDefinition = "NVARCHAR(200)")
    private String title;

    // Tên phim tiếng Anh (tùy chọn)
    @Column(name = "title_en", columnDefinition = "NVARCHAR(200)")
    private String titleEn;

    // Mô tả / nội dung phim
    // NVARCHAR(MAX) để hỗ trợ Unicode tiếng Việt trên SQL Server
    @Column(columnDefinition = "NVARCHAR(MAX)")
    private String description;

    // Đường dẫn ảnh poster (lưu trong thư mục uploads/)
    @Column(length = 500)
    private String poster;

    // Link trailer YouTube. VD: "https://youtube.com/watch?v=abc123"
    @Column(length = 500)
    private String trailer;

    // Thời lượng phim (đơn vị: phút)
    @Column(nullable = false)
    private Integer duration;

    // Ngày khởi chiếu
    @Column(name = "release_date")
    private LocalDate releaseDate;

    // Ngày kết thúc chiếu
    @Column(name = "end_date")
    private LocalDate endDate;

    // Đạo diễn
    @Column(columnDefinition = "NVARCHAR(200)")
    private String director;

    // Diễn viên (cách nhau bởi dấu phẩy)
    @Column(columnDefinition = "NVARCHAR(500)")
    private String actors;

    // Phân loại độ tuổi: P (mọi tuổi), C13, C16, C18
    @Enumerated(EnumType.STRING)
    @Column(name = "age_rating", length = 5)
    @Builder.Default
    private AgeRating ageRating = AgeRating.P;

    // Điểm đánh giá trung bình (0-10)
    @Column(precision = 2)
    @Builder.Default
    private Double rating = 0.0;

    // Trạng thái: COMING_SOON (sắp chiếu), NOW_SHOWING (đang chiếu), ENDED (hết chiếu)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private MovieStatus status = MovieStatus.COMING_SOON;

    // Ngày thêm phim vào hệ thống
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    // ===== QUAN HỆ VỚI CÁC BẢNG KHÁC =====

    /**
     * Quan hệ NHIỀU-NHIỀU với Genre (thể loại phim)
     * 
     * Một phim có thể thuộc nhiều thể loại (Hành động + Khoa học viễn tưởng)
     * Một thể loại có thể chứa nhiều phim
     * 
     * @JoinTable tạo bảng trung gian "movie_genres" với 2 cột:
     * - movie_id: trỏ đến bảng movies
     * - genre_id: trỏ đến bảng genres
     */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "movie_genres",
        joinColumns = @JoinColumn(name = "movie_id"),
        inverseJoinColumns = @JoinColumn(name = "genre_id")
    )
    @Builder.Default
    private Set<Genre> genres = new HashSet<>();

    // 1 phim có nhiều suất chiếu
    @OneToMany(mappedBy = "movie", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Showtime> showtimes = new ArrayList<>();

    // 1 phim có nhiều đánh giá
    @OneToMany(mappedBy = "movie", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Review> reviews = new ArrayList<>();
}
