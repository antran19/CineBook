package com.cinebook.controller;

import com.cinebook.model.enums.MovieStatus;
import com.cinebook.repository.MovieRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.*;

/**
 * HomeController - Xử lý hiển thị trang chủ + hệ thống rạp
 * 
 * Trang chủ: hiển thị phim đang chiếu + sắp chiếu
 * Hệ thống rạp: hiển thị bản đồ + danh sách rạp
 */
@Controller
@Slf4j
public class HomeController {

    private final MovieRepository movieRepository;
    private final JdbcTemplate jdbcTemplate;

    // Spring tự inject qua constructor
    public HomeController(MovieRepository movieRepository, JdbcTemplate jdbcTemplate) {
        this.movieRepository = movieRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Trang chủ - hiển thị phim đang chiếu + sắp chiếu
     * URL: GET / hoặc GET /home
     */
    @GetMapping({"/", "/home"})
    public String home(Model model) {
        var nowShowing = movieRepository.findByStatus(MovieStatus.NOW_SHOWING);
        // Sắp xếp theo rating giảm dần để phim hot nhất hiện trên banner đầu tiên
        nowShowing.sort((a, b) -> Double.compare(b.getRating(), a.getRating()));
        var comingSoon = movieRepository.findByStatus(MovieStatus.COMING_SOON);
        model.addAttribute("nowShowingMovies", nowShowing);
        model.addAttribute("comingSoonMovies", comingSoon);
        log.info("📄 Trang chủ: {} phim đang chiếu, {} phim sắp chiếu",
                nowShowing.size(), comingSoon.size());
        return "home";
    }

    /**
     * 🗺️ Trang hệ thống rạp - bản đồ + danh sách rạp
     * URL: GET /cinemas
     * 
     * Dùng JdbcTemplate (native SQL) thay vì JPA Repository
     * để tránh Hibernate lazy-loading gây lag/deadlock
     */
    @GetMapping("/cinemas")
    public String cinemas(Model model) {
        // Query trực tiếp bằng SQL thuần - nhanh, không lazy loading
        String sql = "SELECT name, address, city, phone, latitude, longitude FROM cinemas WHERE is_active = 1";
        List<Map<String, Object>> cinemas = jdbcTemplate.queryForList(sql);
        model.addAttribute("cinemas", cinemas);
        log.info("🗺️ Trang hệ thống rạp: {} rạp", cinemas.size());
        return "cinema/list";
    }
}
