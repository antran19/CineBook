package com.cinebook.controller;

import com.cinebook.model.entity.Movie;
import com.cinebook.model.entity.Review;
import com.cinebook.model.entity.Showtime;
import com.cinebook.model.entity.User;
import com.cinebook.model.enums.MovieStatus;
import com.cinebook.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cinebook.model.enums.AgeRating;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * MovieController - Xử lý trang danh sách phim, chi tiết phim, và đánh giá
 */
@Controller
@RequestMapping("/movies")
@Slf4j
public class MovieController {

    private final MovieRepository movieRepository;
    private final ShowtimeRepository showtimeRepository;
    private final CinemaRepository cinemaRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final GenreRepository genreRepository;

    public MovieController(MovieRepository movieRepository,
                           ShowtimeRepository showtimeRepository,
                           CinemaRepository cinemaRepository,
                           ReviewRepository reviewRepository,
                           UserRepository userRepository,
                           GenreRepository genreRepository) {
        this.movieRepository = movieRepository;
        this.showtimeRepository = showtimeRepository;
        this.cinemaRepository = cinemaRepository;
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
        this.genreRepository = genreRepository;
    }

    /**
     * Trang danh sách phim với lọc nâng cao
     * GET /movies?status=NOW_SHOWING&genre=1&age=C13&sort=rating
     */
    @GetMapping
    public String listMovies(@RequestParam(defaultValue = "NOW_SHOWING") String status,
                             @RequestParam(required = false) Long genre,
                             @RequestParam(required = false) String age,
                             @RequestParam(defaultValue = "newest") String sort,
                             Model model) {
        List<Movie> movies;
        MovieStatus movieStatus;
        try {
            movieStatus = MovieStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            movieStatus = MovieStatus.NOW_SHOWING;
        }
        final MovieStatus finalStatus = movieStatus;

        // Lọc theo thể loại hoặc lấy tất cả theo status
        if (genre != null) {
            movies = movieRepository.findByGenreId(genre);
            movies = movies.stream().filter(m -> m.getStatus() == finalStatus).collect(Collectors.toList());
        } else {
            movies = movieRepository.findByStatus(finalStatus);
        }

        // Lọc theo phân loại tuổi
        if (age != null && !age.isEmpty()) {
            try {
                AgeRating ageRating = AgeRating.valueOf(age);
                movies = movies.stream().filter(m -> m.getAgeRating() == ageRating).collect(Collectors.toList());
            } catch (IllegalArgumentException ignored) {}
        }

        // Sắp xếp
        switch (sort) {
            case "rating" -> movies.sort(Comparator.comparingDouble(Movie::getRating).reversed());
            case "name" -> movies.sort(Comparator.comparing(Movie::getTitle));
            case "duration" -> movies.sort(Comparator.comparingInt(Movie::getDuration));
            default -> movies.sort(Comparator.comparing(Movie::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        }

        model.addAttribute("movies", movies);
        model.addAttribute("currentStatus", movieStatus);
        model.addAttribute("allStatuses", MovieStatus.values());
        model.addAttribute("genres", genreRepository.findAll());
        model.addAttribute("ageRatings", AgeRating.values());
        model.addAttribute("selectedGenre", genre);
        model.addAttribute("selectedAge", age);
        model.addAttribute("selectedSort", sort);

        return "movie/list";
    }

    /**
     * Tìm kiếm phim
     * GET /movies/search?q=avengers
     * Tìm theo: tên VN, tên EN, đạo diễn, diễn viên
     */
    @GetMapping("/search")
    public String searchMovies(@RequestParam(name = "q", defaultValue = "") String query, Model model) {
        List<Movie> results = List.of(); // Danh sách rỗng mặc định

        if (!query.trim().isEmpty()) {
            results = movieRepository.searchAll(query.trim());
            log.info("🔍 Tìm kiếm: '{}' → {} kết quả", query, results.size());
        }

        model.addAttribute("movies", results);
        model.addAttribute("query", query);
        model.addAttribute("resultCount", results.size());
        return "movie/search";
    }

    /**
     * Trang chi tiết phim + đánh giá
     * GET /movies/1
     */
    @GetMapping("/{id}")
    public String movieDetail(@PathVariable Long id,
                              @AuthenticationPrincipal UserDetails userDetails,
                              Model model) {
        Movie movie = movieRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phim với ID: " + id));

        // Lấy suất chiếu tương lai (bao gồm cả pre-sale cho phim sắp chiếu)
        List<Showtime> showtimes = showtimeRepository.findUpcomingByMovieId(id, LocalDateTime.now());

        // Nhóm suất chiếu theo rạp → ngày
        Map<String, Map<LocalDate, List<Showtime>>> groupedShowtimes = showtimes.stream()
                .collect(Collectors.groupingBy(
                        st -> st.getScreen().getCinema().getName(),
                        Collectors.groupingBy(st -> st.getStartTime().toLocalDate())
                ));

        // Lấy danh sách đánh giá + điểm trung bình
        var reviews = reviewRepository.findByMovieIdOrderByCreatedAtDesc(movie.getId());
        Double avgRating = reviewRepository.calculateAverageRating(movie.getId());

        // Kiểm tra user hiện tại đã đánh giá chưa (để ẩn/hiện form)
        boolean hasReviewed = false;
        if (userDetails != null) {
            User user = userRepository.findByUsername(userDetails.getUsername()).orElse(null);
            if (user != null) {
                hasReviewed = reviewRepository.existsByUserIdAndMovieId(user.getId(), movie.getId());
            }
        }

        model.addAttribute("movie", movie);
        model.addAttribute("groupedShowtimes", groupedShowtimes);
        model.addAttribute("reviews", reviews);
        model.addAttribute("avgRating", avgRating);
        model.addAttribute("reviewCount", reviews.size());
        model.addAttribute("hasReviewed", hasReviewed);
        model.addAttribute("cinemas", cinemaRepository.findByIsActiveTrue());

        return "movie/detail";
    }

    // ============================================
    // ĐÁNH GIÁ PHIM - Phase 9
    // ============================================

    /**
     * Gửi đánh giá phim (POST)
     * Mỗi user chỉ được đánh giá 1 phim 1 lần
     */
    @PostMapping("/{id}/review")
    public String submitReview(@PathVariable Long id,
                               @RequestParam Integer rating,
                               @RequestParam(required = false) String comment,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        // Kiểm tra đăng nhập
        if (userDetails == null) {
            redirectAttributes.addFlashAttribute("error", "Vui lòng đăng nhập để đánh giá!");
            return "redirect:/auth/login";
        }

        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));
        Movie movie = movieRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Phim không tồn tại"));

        // Kiểm tra đã đánh giá chưa
        if (reviewRepository.existsByUserIdAndMovieId(user.getId(), movie.getId())) {
            redirectAttributes.addFlashAttribute("error", "Bạn đã đánh giá phim này rồi!");
            return "redirect:/movies/" + id;
        }

        // Validate rating (1-10)
        if (rating < 1 || rating > 10) {
            redirectAttributes.addFlashAttribute("error", "Điểm đánh giá phải từ 1 đến 10!");
            return "redirect:/movies/" + id;
        }

        // Tạo review mới
        Review review = Review.builder()
                .user(user)
                .movie(movie)
                .rating(rating)
                .comment(comment != null && !comment.trim().isEmpty() ? comment.trim() : null)
                .build();
        reviewRepository.save(review);

        // Cập nhật điểm trung bình vào movie
        Double newAvg = reviewRepository.calculateAverageRating(movie.getId());
        movie.setRating(newAvg);
        movieRepository.save(movie);

        log.info("⭐ Đánh giá mới: {} → {} ({}⭐) - {}",
                user.getUsername(), movie.getTitle(), rating, comment);

        redirectAttributes.addFlashAttribute("success", "Cảm ơn bạn đã đánh giá phim!");
        return "redirect:/movies/" + id;
    }
}
