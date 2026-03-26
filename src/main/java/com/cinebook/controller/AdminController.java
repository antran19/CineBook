package com.cinebook.controller;

import com.cinebook.model.entity.*;
import com.cinebook.model.enums.*;
import com.cinebook.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
@Slf4j
public class AdminController {

    private final MovieRepository movieRepository;
    private final GenreRepository genreRepository;
    private final CinemaRepository cinemaRepository;
    private final ScreenRepository screenRepository;
    private final ShowtimeRepository showtimeRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final ComboRepository comboRepository;
    private final PromotionRepository promotionRepository;
    private final SeatRepository seatRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminController(MovieRepository movieRepository, GenreRepository genreRepository,
                           CinemaRepository cinemaRepository, ScreenRepository screenRepository,
                           ShowtimeRepository showtimeRepository, BookingRepository bookingRepository,
                           UserRepository userRepository, ComboRepository comboRepository,
                           PromotionRepository promotionRepository, SeatRepository seatRepository,
                           AuditLogRepository auditLogRepository, PasswordEncoder passwordEncoder) {
        this.movieRepository = movieRepository;
        this.genreRepository = genreRepository;
        this.cinemaRepository = cinemaRepository;
        this.screenRepository = screenRepository;
        this.showtimeRepository = showtimeRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.comboRepository = comboRepository;
        this.promotionRepository = promotionRepository;
        this.seatRepository = seatRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private void logAction(String action, String entity, Long entityId, String details,
                           HttpServletRequest request, UserDetails userDetails) {
        AuditLog al = AuditLog.builder()
                .action(action).entity(entity).entityId(entityId).details(details)
                .username(userDetails != null ? userDetails.getUsername() : "system")
                .ipAddress(request != null ? request.getRemoteAddr() : "unknown").build();
        auditLogRepository.save(al);
    }

    // ========== DASHBOARD ==========
    @GetMapping({"", "/", "/dashboard"})
    public String dashboard(Model model) {
        long totalMovies = movieRepository.count();
        long totalUsers = userRepository.count();
        long totalBookings = bookingRepository.count();

        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1);
        Long todayRevenue = bookingRepository.calculateRevenue(startOfDay, endOfDay);
        LocalDateTime startOfMonth = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        Long monthRevenue = bookingRepository.calculateRevenue(startOfMonth, endOfDay);

        List<Booking> recentBookings = bookingRepository.findAll(
                org.springframework.data.domain.PageRequest.of(0, 10,
                        org.springframework.data.domain.Sort.by("createdAt").descending())
        ).getContent();
        List<Movie> nowShowingMovies = movieRepository.findByStatus(MovieStatus.NOW_SHOWING);

        List<String> chartLabels = new ArrayList<>();
        List<Long> chartData = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            Long revenue = bookingRepository.calculateRevenue(date.atStartOfDay(), date.plusDays(1).atStartOfDay());
            chartLabels.add(date.getDayOfMonth() + "/" + date.getMonthValue());
            chartData.add(revenue != null ? revenue : 0);
        }

        List<Object[]> topMovies = bookingRepository.findTopMovies();
        List<String> topMovieNames = new ArrayList<>();
        List<Long> topMovieTickets = new ArrayList<>();
        for (Object[] row : topMovies) {
            topMovieNames.add((String) row[0]);
            topMovieTickets.add((Long) row[1]);
        }

        model.addAttribute("totalMovies", totalMovies);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalBookings", totalBookings);
        model.addAttribute("todayRevenue", todayRevenue != null ? todayRevenue : 0);
        model.addAttribute("monthRevenue", monthRevenue != null ? monthRevenue : 0);
        model.addAttribute("recentBookings", recentBookings);
        model.addAttribute("nowShowingMovies", nowShowingMovies);
        model.addAttribute("chartLabels", chartLabels);
        model.addAttribute("chartData", chartData);
        model.addAttribute("topMovieNames", topMovieNames);
        model.addAttribute("topMovieTickets", topMovieTickets);

        // Danh sách đơn hàng chờ xác nhận chuyển khoản (PENDING_VERIFICATION)
        // Admin check app ngân hàng thấy tiền vào → bấm "Đã nhận tiền" để xuất vé cho khách
        List<Booking> pendingTransfers = bookingRepository.findByStatus(BookingStatus.PENDING_VERIFICATION);
        model.addAttribute("pendingTransfers", pendingTransfers);

        return "admin/dashboard";
    }

    // ========== QUẢN LÝ PHIM ==========
    @GetMapping("/movies")
    public String listMovies(Model model) {
        model.addAttribute("movies", movieRepository.findAll());
        return "admin/movies";
    }

    @GetMapping("/movies/add")
    public String addMovieForm(Model model) {
        model.addAttribute("movie", new Movie());
        model.addAttribute("genres", genreRepository.findAll());
        model.addAttribute("statuses", MovieStatus.values());
        model.addAttribute("ageRatings", AgeRating.values());
        return "admin/movie-form";
    }

    @PostMapping("/movies/save")
    public String saveMovie(@RequestParam String title, @RequestParam(required = false) String titleEn,
                            @RequestParam(required = false) String description, @RequestParam Integer duration,
                            @RequestParam(required = false) String releaseDate, @RequestParam(required = false) String endDate,
                            @RequestParam(required = false) String director, @RequestParam(required = false) String actors,
                            @RequestParam String ageRating, @RequestParam String status,
                            @RequestParam(required = false) List<Long> genreIds,
                            @RequestParam(required = false) Long movieId,
                            @RequestParam(required = false) MultipartFile posterFile,
                            @AuthenticationPrincipal UserDetails userDetails, HttpServletRequest request,
                            RedirectAttributes redirectAttributes) {
        try {
            Movie movie;
            boolean isNew = (movieId == null);
            if (!isNew) {
                movie = movieRepository.findById(movieId).orElseThrow(() -> new RuntimeException("Không tìm thấy phim"));
            } else {
                movie = new Movie();
            }
            movie.setTitle(title); movie.setTitleEn(titleEn); movie.setDescription(description);
            movie.setDuration(duration); movie.setDirector(director); movie.setActors(actors);
            movie.setAgeRating(AgeRating.valueOf(ageRating)); movie.setStatus(MovieStatus.valueOf(status));
            if (releaseDate != null && !releaseDate.isEmpty()) movie.setReleaseDate(LocalDate.parse(releaseDate));
            if (endDate != null && !endDate.isEmpty()) movie.setEndDate(LocalDate.parse(endDate));
            if (genreIds != null && !genreIds.isEmpty()) movie.setGenres(new HashSet<>(genreRepository.findAllById(genreIds)));
            if (posterFile != null && !posterFile.isEmpty()) {
                String ext = posterFile.getOriginalFilename().substring(posterFile.getOriginalFilename().lastIndexOf("."));
                String filename = UUID.randomUUID() + ext;
                Path uploadDir = Paths.get("uploads");
                if (!Files.exists(uploadDir)) Files.createDirectories(uploadDir);
                posterFile.transferTo(uploadDir.resolve(filename).toFile());
                movie.setPoster(filename);
            }
            movieRepository.save(movie);
            logAction(isNew ? "CREATE" : "UPDATE", "Movie", movie.getId(), (isNew ? "Thêm" : "Sửa") + " phim: " + title, request, userDetails);
            redirectAttributes.addFlashAttribute("success", isNew ? "Thêm phim mới thành công!" : "Cập nhật phim thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Lỗi: " + e.getMessage());
        }
        return "redirect:/admin/movies";
    }

    @GetMapping("/movies/edit/{id}")
    public String editMovieForm(@PathVariable Long id, Model model) {
        Movie movie = movieRepository.findById(id).orElseThrow(() -> new RuntimeException("Không tìm thấy phim"));
        model.addAttribute("movie", movie);
        model.addAttribute("genres", genreRepository.findAll());
        model.addAttribute("statuses", MovieStatus.values());
        model.addAttribute("ageRatings", AgeRating.values());
        model.addAttribute("selectedGenreIds", movie.getGenres().stream().map(Genre::getId).collect(Collectors.toSet()));
        return "admin/movie-form";
    }

    @PostMapping("/movies/delete/{id}")
    public String deleteMovie(@PathVariable Long id, @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            Movie m = movieRepository.findById(id).orElseThrow();
            movieRepository.delete(m);
            logAction("DELETE", "Movie", id, "Xóa phim: " + m.getTitle(), req, ud);
            ra.addFlashAttribute("success", "Đã xóa phim: " + m.getTitle());
        } catch (Exception e) { ra.addFlashAttribute("error", "Không thể xóa: " + e.getMessage()); }
        return "redirect:/admin/movies";
    }

    // ========== SUẤT CHIẾU ==========
    @GetMapping("/showtimes")
    public String listShowtimes(Model model) {
        model.addAttribute("showtimes", showtimeRepository.findAll());
        model.addAttribute("movies", movieRepository.findByStatus(MovieStatus.NOW_SHOWING));
        model.addAttribute("screens", screenRepository.findAll());
        return "admin/showtimes";
    }

    @PostMapping("/showtimes/add")
    public String addShowtime(@RequestParam Long movieId, @RequestParam Long screenId,
                              @RequestParam String startTime, @RequestParam BigDecimal basePrice,
                              @RequestParam(defaultValue = "TWO_D") String format,
                              @RequestParam(defaultValue = "SUBTITLED") String language,
                              @RequestParam(required = false, defaultValue = "false") boolean isPreSale,
                              @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            Movie movie = movieRepository.findById(movieId).orElseThrow();
            Screen screen = screenRepository.findById(screenId).orElseThrow();
            LocalDateTime start = LocalDateTime.parse(startTime);
            Showtime st = Showtime.builder().movie(movie).screen(screen).startTime(start)
                    .endTime(start.plusMinutes(movie.getDuration() + 15)).basePrice(basePrice)
                    .format(com.cinebook.model.enums.ShowtimeFormat.valueOf(format))
                    .language(com.cinebook.model.enums.ShowtimeLanguage.valueOf(language))
                    .isPreSale(isPreSale)
                    .build();
            showtimeRepository.save(st);
            logAction("CREATE", "Showtime", st.getId(), "Thêm suất chiếu: " + movie.getTitle() + " - " + start + " [" + format + "]", req, ud);
            ra.addFlashAttribute("success", "Thêm suất chiếu thành công!");
        } catch (Exception e) { ra.addFlashAttribute("error", "Lỗi: " + e.getMessage()); }
        return "redirect:/admin/showtimes";
    }

    @PostMapping("/showtimes/delete/{id}")
    public String deleteShowtime(@PathVariable Long id, RedirectAttributes ra) {
        try { showtimeRepository.deleteById(id); ra.addFlashAttribute("success", "Đã xóa suất chiếu!"); }
        catch (Exception e) { ra.addFlashAttribute("error", "Lỗi: " + e.getMessage()); }
        return "redirect:/admin/showtimes";
    }

    // ========== ĐƠN ĐẶT VÉ ==========
    @GetMapping("/bookings")
    public String listBookings(Model model) {
        model.addAttribute("bookings", bookingRepository.findAll(org.springframework.data.domain.Sort.by("createdAt").descending()));
        return "admin/bookings";
    }

    // ========== B2: QUẢN LÝ RẠP & PHÒNG CHIẾU ==========
    @GetMapping("/cinemas")
    public String listCinemas(Model model) {
        model.addAttribute("cinemas", cinemaRepository.findAll());
        model.addAttribute("screenTypes", ScreenType.values());
        return "admin/cinemas";
    }

    @PostMapping("/cinemas/save")
    public String saveCinema(@RequestParam(required = false) Long cinemaId,
                             @RequestParam String name, @RequestParam String address,
                             @RequestParam String city, @RequestParam(required = false) String phone,
                             @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            Cinema cinema; boolean isNew = (cinemaId == null);
            if (!isNew) { cinema = cinemaRepository.findById(cinemaId).orElseThrow(); }
            else { cinema = new Cinema(); }
            cinema.setName(name); cinema.setAddress(address); cinema.setCity(city); cinema.setPhone(phone);
            cinemaRepository.save(cinema);
            logAction(isNew ? "CREATE" : "UPDATE", "Cinema", cinema.getId(), (isNew ? "Thêm" : "Sửa") + " rạp: " + name, req, ud);
            ra.addFlashAttribute("success", isNew ? "Thêm rạp thành công!" : "Cập nhật rạp thành công!");
        } catch (Exception e) { ra.addFlashAttribute("error", "Lỗi: " + e.getMessage()); }
        return "redirect:/admin/cinemas";
    }

    @PostMapping("/cinemas/delete/{id}")
    public String deleteCinema(@PathVariable Long id, @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            Cinema c = cinemaRepository.findById(id).orElseThrow();
            cinemaRepository.delete(c);
            logAction("DELETE", "Cinema", id, "Xóa rạp: " + c.getName(), req, ud);
            ra.addFlashAttribute("success", "Đã xóa rạp: " + c.getName());
        } catch (Exception e) { ra.addFlashAttribute("error", "Không thể xóa rạp (có phòng chiếu liên kết)"); }
        return "redirect:/admin/cinemas";
    }

    @PostMapping("/screens/save")
    public String saveScreen(@RequestParam Long cinemaId, @RequestParam String name,
                             @RequestParam Integer totalSeats, @RequestParam String type,
                             @RequestParam(required = false) Long screenId,
                             @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            Cinema cinema = cinemaRepository.findById(cinemaId).orElseThrow();
            Screen screen; boolean isNew = (screenId == null);
            if (!isNew) { screen = screenRepository.findById(screenId).orElseThrow(); }
            else { screen = new Screen(); }
            screen.setCinema(cinema); screen.setName(name); screen.setTotalSeats(totalSeats);
            screen.setType(ScreenType.valueOf(type));
            screenRepository.save(screen);
            if (isNew) createSeatsForScreen(screen, totalSeats);
            logAction(isNew ? "CREATE" : "UPDATE", "Screen", screen.getId(),
                    (isNew ? "Thêm" : "Sửa") + " phòng: " + name + " (Rạp: " + cinema.getName() + ")", req, ud);
            ra.addFlashAttribute("success", isNew ? "Thêm phòng chiếu thành công!" : "Cập nhật phòng thành công!");
        } catch (Exception e) { ra.addFlashAttribute("error", "Lỗi: " + e.getMessage()); }
        return "redirect:/admin/cinemas";
    }

    private void createSeatsForScreen(Screen screen, int totalSeats) {
        String[] rows = {"A", "B", "C", "D", "E", "F", "G", "H"};
        int seatsPerRow = Math.max(8, totalSeats / rows.length);
        for (String row : rows) {
            SeatType type = row.compareTo("F") >= 0 && row.compareTo("G") <= 0
                    ? SeatType.VIP : row.equals("H") ? SeatType.COUPLE : SeatType.STANDARD;
            int count = row.equals("H") ? 5 : seatsPerRow;
            for (int i = 1; i <= count; i++)
                seatRepository.save(Seat.builder().screen(screen).rowName(row).seatNumber(i).type(type).build());
        }
    }

    @PostMapping("/screens/delete/{id}")
    public String deleteScreen(@PathVariable Long id, @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            Screen s = screenRepository.findById(id).orElseThrow();
            screenRepository.delete(s);
            logAction("DELETE", "Screen", id, "Xóa phòng: " + s.getName(), req, ud);
            ra.addFlashAttribute("success", "Đã xóa phòng: " + s.getName());
        } catch (Exception e) { ra.addFlashAttribute("error", "Không thể xóa phòng (có suất chiếu liên kết)"); }
        return "redirect:/admin/cinemas";
    }

    // ========== B3: QUẢN LÝ KHUYẾN MÃI ==========
    @GetMapping("/promotions")
    public String listPromotions(Model model) {
        model.addAttribute("promotions", promotionRepository.findAll());
        return "admin/promotions";
    }

    @PostMapping("/promotions/save")
    public String savePromotion(@RequestParam(required = false) Long promotionId,
                                @RequestParam String code, @RequestParam String name,
                                @RequestParam(required = false) String description,
                                @RequestParam BigDecimal discountPercent,
                                @RequestParam(required = false) BigDecimal maxDiscount,
                                @RequestParam String startDate, @RequestParam String endDate,
                                @RequestParam(required = false) Integer usageLimit,
                                @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            Promotion p; boolean isNew = (promotionId == null);
            if (!isNew) { p = promotionRepository.findById(promotionId).orElseThrow(); }
            else { p = new Promotion(); }
            p.setCode(code.toUpperCase()); p.setName(name); p.setDescription(description);
            p.setDiscountPercent(discountPercent); p.setMaxDiscount(maxDiscount);
            p.setStartDate(LocalDate.parse(startDate)); p.setEndDate(LocalDate.parse(endDate));
            p.setUsageLimit(usageLimit);
            promotionRepository.save(p);
            logAction(isNew ? "CREATE" : "UPDATE", "Promotion", p.getId(), (isNew ? "Thêm" : "Sửa") + " khuyến mãi: " + code, req, ud);
            ra.addFlashAttribute("success", isNew ? "Thêm khuyến mãi thành công!" : "Cập nhật thành công!");
        } catch (Exception e) { ra.addFlashAttribute("error", "Lỗi: " + e.getMessage()); }
        return "redirect:/admin/promotions";
    }

    @PostMapping("/promotions/toggle/{id}")
    public String togglePromotion(@PathVariable Long id, @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            Promotion p = promotionRepository.findById(id).orElseThrow();
            p.setIsActive(!p.getIsActive()); promotionRepository.save(p);
            logAction("UPDATE", "Promotion", id, (p.getIsActive() ? "Kích hoạt" : "Tắt") + " KM: " + p.getCode(), req, ud);
            ra.addFlashAttribute("success", p.getIsActive() ? "Đã kích hoạt!" : "Đã tắt khuyến mãi!");
        } catch (Exception e) { ra.addFlashAttribute("error", "Lỗi: " + e.getMessage()); }
        return "redirect:/admin/promotions";
    }

    @PostMapping("/promotions/delete/{id}")
    public String deletePromotion(@PathVariable Long id, @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            Promotion p = promotionRepository.findById(id).orElseThrow();
            promotionRepository.delete(p);
            logAction("DELETE", "Promotion", id, "Xóa KM: " + p.getCode(), req, ud);
            ra.addFlashAttribute("success", "Đã xóa khuyến mãi: " + p.getCode());
        } catch (Exception e) { ra.addFlashAttribute("error", "Lỗi: " + e.getMessage()); }
        return "redirect:/admin/promotions";
    }

    // ========== B4: QUẢN LÝ COMBO BẮP NƯỚC ==========
    @GetMapping("/combos")
    public String listCombos(Model model) {
        model.addAttribute("combos", comboRepository.findAll());
        return "admin/combos";
    }

    @PostMapping("/combos/save")
    public String saveCombo(@RequestParam(required = false) Long comboId,
                            @RequestParam String name, @RequestParam(required = false) String description,
                            @RequestParam BigDecimal price,
                            @RequestParam(required = false) MultipartFile imageFile,
                            @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            Combo combo; boolean isNew = (comboId == null);
            if (!isNew) { combo = comboRepository.findById(comboId).orElseThrow(); }
            else { combo = new Combo(); }
            combo.setName(name); combo.setDescription(description); combo.setPrice(price);
            if (imageFile != null && !imageFile.isEmpty()) {
                String ext = imageFile.getOriginalFilename().substring(imageFile.getOriginalFilename().lastIndexOf("."));
                String fn = "combo_" + UUID.randomUUID() + ext;
                Path dir = Paths.get("uploads"); if (!Files.exists(dir)) Files.createDirectories(dir);
                imageFile.transferTo(dir.resolve(fn).toFile()); combo.setImage(fn);
            }
            comboRepository.save(combo);
            logAction(isNew ? "CREATE" : "UPDATE", "Combo", combo.getId(), (isNew ? "Thêm" : "Sửa") + " combo: " + name, req, ud);
            ra.addFlashAttribute("success", isNew ? "Thêm combo thành công!" : "Cập nhật combo thành công!");
        } catch (Exception e) { ra.addFlashAttribute("error", "Lỗi: " + e.getMessage()); }
        return "redirect:/admin/combos";
    }

    @PostMapping("/combos/toggle/{id}")
    public String toggleCombo(@PathVariable Long id, @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            Combo c = comboRepository.findById(id).orElseThrow();
            c.setIsActive(!c.getIsActive()); comboRepository.save(c);
            logAction("UPDATE", "Combo", id, (c.getIsActive() ? "Kích hoạt" : "Tắt") + " combo: " + c.getName(), req, ud);
            ra.addFlashAttribute("success", c.getIsActive() ? "Đã kích hoạt!" : "Đã ẩn combo!");
        } catch (Exception e) { ra.addFlashAttribute("error", "Lỗi: " + e.getMessage()); }
        return "redirect:/admin/combos";
    }

    @PostMapping("/combos/delete/{id}")
    public String deleteCombo(@PathVariable Long id, @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            Combo c = comboRepository.findById(id).orElseThrow();
            comboRepository.delete(c);
            logAction("DELETE", "Combo", id, "Xóa combo: " + c.getName(), req, ud);
            ra.addFlashAttribute("success", "Đã xóa combo: " + c.getName());
        } catch (Exception e) { ra.addFlashAttribute("error", "Lỗi: " + e.getMessage()); }
        return "redirect:/admin/combos";
    }

    // ========== B5: AUDIT LOG ==========
    @GetMapping("/audit-logs")
    public String auditLogs(@RequestParam(defaultValue = "0") int page, Model model) {
        var logs = auditLogRepository.findAllByOrderByCreatedAtDesc(
                org.springframework.data.domain.PageRequest.of(page, 30));
        model.addAttribute("logs", logs);
        model.addAttribute("currentPage", page);
        return "admin/audit-logs";
    }

    // ========== B6: QUẢN LÝ USER ==========
    @GetMapping("/users")
    public String listUsers(Model model) {
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("roles", Role.values());
        return "admin/users";
    }

    @PostMapping("/users/toggle/{id}")
    public String toggleUser(@PathVariable Long id, @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            User u = userRepository.findById(id).orElseThrow();
            if (u.getRole() == Role.ADMIN) { ra.addFlashAttribute("error", "Không thể khóa Admin!"); return "redirect:/admin/users"; }
            u.setIsActive(!u.getIsActive()); userRepository.save(u);
            logAction(u.getIsActive() ? "UNLOCK" : "LOCK", "User", id,
                    (u.getIsActive() ? "Mở khóa" : "Khóa") + ": " + u.getUsername(), req, ud);
            ra.addFlashAttribute("success", u.getIsActive() ? "Đã mở khóa: " + u.getUsername() : "Đã khóa: " + u.getUsername());
        } catch (Exception e) { ra.addFlashAttribute("error", "Lỗi: " + e.getMessage()); }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/change-role/{id}")
    public String changeUserRole(@PathVariable Long id, @RequestParam String role,
                                 @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            User u = userRepository.findById(id).orElseThrow();
            Role oldRole = u.getRole(); Role newRole = Role.valueOf(role);
            u.setRole(newRole); userRepository.save(u);
            logAction("UPDATE", "User", id, "Đổi role: " + u.getUsername() + " (" + oldRole + " → " + newRole + ")", req, ud);
            ra.addFlashAttribute("success", "Đã đổi role " + u.getUsername() + " thành " + newRole);
        } catch (Exception e) { ra.addFlashAttribute("error", "Lỗi: " + e.getMessage()); }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/reset-password/{id}")
    public String resetUserPassword(@PathVariable Long id, @AuthenticationPrincipal UserDetails ud, HttpServletRequest req, RedirectAttributes ra) {
        try {
            User u = userRepository.findById(id).orElseThrow();
            u.setPassword(passwordEncoder.encode("123456")); userRepository.save(u);
            logAction("UPDATE", "User", id, "Reset mật khẩu: " + u.getUsername(), req, ud);
            ra.addFlashAttribute("success", "Đã reset mật khẩu " + u.getUsername() + " thành 123456");
        } catch (Exception e) { ra.addFlashAttribute("error", "Lỗi: " + e.getMessage()); }
        return "redirect:/admin/users";
    }
}
