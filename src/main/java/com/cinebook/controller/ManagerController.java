package com.cinebook.controller;

import com.cinebook.model.entity.*;
import com.cinebook.model.enums.*;
import com.cinebook.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * ManagerController - Trang quản lý dành cho MANAGER (Quản lý rạp)
 * 
 * MANAGER chỉ thấy dữ liệu của RẠP MÌNH quản lý:
 * - Xem doanh thu rạp mình
 * - Quản lý suất chiếu rạp mình
 * - Xem đơn đặt vé tại rạp mình
 * - KHÔNG được thêm/sửa/xóa phim (chỉ ADMIN)
 * 
 * URL: /manager/**
 * Quyền: ADMIN + MANAGER
 */
@Controller
@RequestMapping("/manager")
@Slf4j
public class ManagerController {

    private final UserRepository userRepository;
    private final MovieRepository movieRepository;
    private final ShowtimeRepository showtimeRepository;
    private final ScreenRepository screenRepository;
    private final BookingRepository bookingRepository;

    public ManagerController(UserRepository userRepository,
                             MovieRepository movieRepository,
                             ShowtimeRepository showtimeRepository,
                             ScreenRepository screenRepository,
                             BookingRepository bookingRepository) {
        this.userRepository = userRepository;
        this.movieRepository = movieRepository;
        this.showtimeRepository = showtimeRepository;
        this.screenRepository = screenRepository;
        this.bookingRepository = bookingRepository;
    }

    /**
     * Lấy Cinema mà Manager đang quản lý
     * ADMIN truy cập /manager/** thì mặc định thấy tất cả
     */
    private Cinema getManagedCinema(UserDetails userDetails) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));
        return user.getManagedCinema();
    }

    // ================================================
    // DASHBOARD - Thống kê rạp
    // ================================================
    @GetMapping({"", "/", "/dashboard"})
    public String dashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Cinema cinema = getManagedCinema(userDetails);

        if (cinema != null) {
            // Đếm suất chiếu tại rạp
            List<Screen> screens = screenRepository.findByCinemaId(cinema.getId());
            long totalShowtimes = 0;
            for (Screen screen : screens) {
                totalShowtimes += showtimeRepository.findByScreenIdAndStartTimeBetween(
                        screen.getId(),
                        LocalDate.now().atStartOfDay(),
                        LocalDate.now().plusDays(1).atStartOfDay()
                ).size();
            }

            model.addAttribute("cinema", cinema);
            model.addAttribute("totalShowtimesToday", totalShowtimes);
            model.addAttribute("screens", screens);
        }

        // Phim đang chiếu
        model.addAttribute("nowShowingMovies", movieRepository.findByStatus(MovieStatus.NOW_SHOWING));

        return "manager/dashboard";
    }

    // ================================================
    // QUẢN LÝ SUẤT CHIẾU (chỉ rạp mình)
    // ================================================
    @GetMapping("/showtimes")
    public String listShowtimes(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Cinema cinema = getManagedCinema(userDetails);

        if (cinema != null) {
            List<Screen> screens = screenRepository.findByCinemaId(cinema.getId());

            // Lấy tất cả suất chiếu của rạp mình
            List<Showtime> showtimes = showtimeRepository.findAll().stream()
                    .filter(st -> st.getScreen().getCinema().getId().equals(cinema.getId()))
                    .toList();

            model.addAttribute("cinema", cinema);
            model.addAttribute("screens", screens);
            model.addAttribute("showtimes", showtimes);
        } else {
            model.addAttribute("showtimes", List.of());
            model.addAttribute("screens", List.of());
        }

        model.addAttribute("movies", movieRepository.findByStatus(MovieStatus.NOW_SHOWING));
        return "manager/showtimes";
    }

    /** Thêm suất chiếu tại rạp mình */
    @PostMapping("/showtimes/add")
    public String addShowtime(@AuthenticationPrincipal UserDetails userDetails,
                              @RequestParam Long movieId,
                              @RequestParam Long screenId,
                              @RequestParam String startTime,
                              @RequestParam BigDecimal basePrice,
                              @RequestParam(defaultValue = "TWO_D") String format,
                              @RequestParam(defaultValue = "SUBTITLED") String language,
                              @RequestParam(required = false, defaultValue = "false") boolean isPreSale,
                              RedirectAttributes redirectAttributes) {
        try {
            Cinema cinema = getManagedCinema(userDetails);
            Screen screen = screenRepository.findById(screenId)
                    .orElseThrow(() -> new RuntimeException("Phòng không tồn tại"));

            // Kiểm tra: screen phải thuộc rạp mình
            if (cinema != null && !screen.getCinema().getId().equals(cinema.getId())) {
                throw new RuntimeException("Phòng chiếu không thuộc rạp bạn quản lý!");
            }

            Movie movie = movieRepository.findById(movieId)
                    .orElseThrow(() -> new RuntimeException("Phim không tồn tại"));

            LocalDateTime start = LocalDateTime.parse(startTime);
            LocalDateTime end = start.plusMinutes(movie.getDuration() + 15);

            Showtime showtime = Showtime.builder()
                    .movie(movie)
                    .screen(screen)
                    .startTime(start)
                    .endTime(end)
                    .basePrice(basePrice)
                    .format(ShowtimeFormat.valueOf(format))
                    .language(ShowtimeLanguage.valueOf(language))
                    .isPreSale(isPreSale)
                    .build();

            showtimeRepository.save(showtime);
            log.info("✅ Manager thêm suất chiếu: {} - {} [{}]", movie.getTitle(), start, format);
            redirectAttributes.addFlashAttribute("success", "Thêm suất chiếu thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Lỗi: " + e.getMessage());
        }
        return "redirect:/manager/showtimes";
    }

    // ================================================
    // XEM ĐƠN ĐẶT VÉ (chỉ rạp mình)
    // ================================================
    @GetMapping("/bookings")
    public String listBookings(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Cinema cinema = getManagedCinema(userDetails);

        List<Booking> bookings;
        if (cinema != null) {
            // Lọc booking theo rạp mình
            bookings = bookingRepository.findAll().stream()
                    .filter(b -> b.getShowtime().getScreen().getCinema().getId().equals(cinema.getId()))
                    .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                    .toList();
        } else {
            bookings = List.of();
        }

        model.addAttribute("bookings", bookings);
        model.addAttribute("cinema", cinema);
        return "manager/bookings";
    }
}
