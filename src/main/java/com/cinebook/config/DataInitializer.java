package com.cinebook.config;

import com.cinebook.model.entity.*;
import com.cinebook.model.enums.*;
import com.cinebook.model.enums.ShowtimeFormat;
import com.cinebook.model.enums.ShowtimeLanguage;
import com.cinebook.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

/**
 * DataInitializer - Tự động thêm dữ liệu mẫu khi chạy ứng dụng lần đầu
 * 
 * CommandLineRunner: Hàm run() được gọi tự động khi Spring Boot khởi động
 * Chỉ thêm dữ liệu khi database trống (kiểm tra bằng count)
 * 
 * @Slf4j: Lombok tự tạo biến "log" để ghi log (thay cho System.out.println)
 */
@Configuration
@Slf4j
public class DataInitializer {

    @Bean
    CommandLineRunner initData(
            UserRepository userRepo,
            GenreRepository genreRepo,
            CinemaRepository cinemaRepo,
            ScreenRepository screenRepo,
            SeatRepository seatRepo,
            MovieRepository movieRepo,
            ShowtimeRepository showtimeRepo,
            ComboRepository comboRepo,
            PromotionRepository promotionRepo,
            PasswordEncoder passwordEncoder
    ) {
        return args -> {
            // Chỉ thêm dữ liệu nếu database trống
            if (userRepo.count() > 0) {
                log.info("📦 Database đã có dữ liệu, bỏ qua việc thêm dữ liệu mẫu.");

                // ===== CẬP NHẬT USER CŨ THIẾU DỮ LIỆU =====
                // Fix cho user tạo trước Phase 8 (thiếu membershipTier, loyaltyPoints...)
                // và user tạo trước khi thêm fullName/email/phone
                userRepo.findAll().forEach(u -> {
                    boolean needUpdate = false;

                    // Fix membershipTier null → mặc định BRONZE
                    if (u.getMembershipTier() == null ||
                        (u.getLoyaltyPoints() == null)) {
                        u.setMembershipTier(com.cinebook.model.enums.MembershipTier.BRONZE);
                        if (u.getLoyaltyPoints() == null) u.setLoyaltyPoints(0);
                        if (u.getTotalPoints() == null) u.setTotalPoints(0);
                        needUpdate = true;
                        log.info("🔧 Fix user '{}': set membershipTier=BRONZE", u.getUsername());
                    }

                    // Fix fullName null
                    if (u.getFullName() == null || u.getFullName().isBlank()) {
                        u.setFullName(u.getUsername()); // Dùng username làm tên tạm
                        needUpdate = true;
                        log.info("🔧 Fix user '{}': set fullName={}", u.getUsername(), u.getFullName());
                    }

                    if (needUpdate) userRepo.save(u);
                });

                // Fix phim cũ chưa có trailer
                movieRepo.findAll().forEach(m -> {
                    boolean changed = false;
                    // Fix trailer nếu thiếu hoặc bị lỗi
                    if (m.getTrailer() == null || m.getTrailer().isBlank()
                            || m.getTrailer().contains("oSKGy3u-OuU")) { // URL cũ bị unavailable
                        if (m.getTitle().contains("Avengers")) {
                            m.setTrailer("https://www.youtube.com/watch?v=6ZfuNTqbHE8");
                        } else if (m.getTitle().contains("Quỷ")) {
                            m.setTrailer("https://www.youtube.com/watch?v=zO18gS2BDfw");
                        } else if (m.getTitle().contains("Doraemon")) {
                            m.setTrailer("https://www.youtube.com/watch?v=s_y30LMaeHs");
                        } else if (m.getTitle().contains("Lật Mặt 7")) {
                            m.setTrailer("https://www.youtube.com/watch?v=QdtPQ0wV53M");
                        } else if (m.getTitle().contains("Mai")) {
                            m.setTrailer("https://www.youtube.com/watch?v=EX6clvId19s");
                        }
                        if (m.getTrailer() != null) {
                            changed = true;
                            log.info("🎬 Fix trailer cho phim: {}", m.getTitle());
                        }
                    }
                    // Fix trailer mới bị sai URL
                    if (m.getTitle().contains("Hoppers") && m.getTrailer() != null && !m.getTrailer().contains("PypDSyIRRSs")) {
                        m.setTrailer("https://www.youtube.com/watch?v=PypDSyIRRSs"); changed = true;
                    } else if (m.getTitle().contains("Avatar") && m.getTrailer() != null && !m.getTrailer().contains("nb_fFj_0rq8")) {
                        m.setTrailer("https://www.youtube.com/watch?v=nb_fFj_0rq8"); changed = true;
                    } else if (m.getTitle().contains("Nhiệm Vụ Bất Khả Thi") && m.getTrailer() != null && !m.getTrailer().contains("fsQgc9pCyDU")) {
                        m.setTrailer("https://www.youtube.com/watch?v=fsQgc9pCyDU"); changed = true;
                    } else if (m.getTitle().contains("Thoát Khỏi Tận Thế") && m.getTrailer() != null && !m.getTrailer().contains("m08TxIsFTRI")) {
                        m.setTrailer("https://www.youtube.com/watch?v=m08TxIsFTRI"); changed = true;
                    } else if (m.getTitle().contains("Cô Dâu") && m.getTrailer() != null && !m.getTrailer().contains("IhgcUArO3Uo")) {
                        m.setTrailer("https://www.youtube.com/watch?v=IhgcUArO3Uo"); changed = true;
                    }
                    // Fix poster nếu thiếu hoặc đang dùng poster cũ
                    if (m.getPoster() == null || m.getPoster().isBlank()
                            || m.getPoster().equals("avengers.png") || m.getPoster().equals("horror.png")) {
                        if (m.getTitle().contains("Avengers")) {
                            m.setPoster("avengers_new.jpg");
                        } else if (m.getTitle().contains("Quỷ")) {
                            m.setPoster("quy_nhap_trang_new.jpg");
                        } else if (m.getTitle().contains("Doraemon")) {
                            m.setPoster("doraemon.png");
                        } else if (m.getTitle().contains("Lật Mặt 7")) {
                            m.setPoster("lat_mat_7.png");
                        } else if (m.getTitle().equals("Mai")) {
                            m.setPoster("mai.png");
                        }
                        if (m.getPoster() != null) {
                            changed = true;
                            log.info("📷 Fix poster cho phim: {}", m.getTitle());
                        }
                    }
                    if (changed) movieRepo.save(m);
                });

                // ===== BỔ SUNG PHIM MỚI NẾU CHƯA CÓ =====
                java.util.Map<String, Runnable> newMovies = new java.util.LinkedHashMap<>();
                List<Genre> allGenres = genreRepo.findAll();
                // Helper: tìm genre theo tên
                java.util.function.Function<String, Genre> findGenre = name ->
                    allGenres.stream().filter(g -> g.getName().equals(name)).findFirst().orElse(null);

                if (movieRepo.findAll().stream().noneMatch(m -> m.getTitle().contains("Hoppers"))) {
                    Movie hoppers = Movie.builder()
                            .title("Hoppers: Thế Giới Song Song").titleEn("Hoppers")
                            .description("Bộ phim hoạt hình mới nhất của Disney/Pixar kể về Mabel, một cô bé 11 tuổi tình cờ phát hiện ra khả năng nhảy qua các chiều không gian song song. Trong hành trình kỳ diệu xuyên qua những thế giới rực rỡ sắc màu và kỳ lạ, Mabel gặp gỡ những phiên bản khác nhau của chính mình và gia đình. Cô bé phải học cách chấp nhận con người thật của mình trước khi các chiều không gian sụp đổ vĩnh viễn.")
                            .duration(105).releaseDate(LocalDate.now().minusDays(25)).endDate(LocalDate.now().plusDays(20))
                            .director("Dan Scanlon").actors("Chloe East, Maya Rudolph, Bobby Moynihan")
                            .ageRating(AgeRating.P).rating(8.3).poster("hoppers.jpg")
                            .trailer("https://www.youtube.com/watch?v=PypDSyIRRSs")
                            .status(MovieStatus.NOW_SHOWING)
                            .genres(new HashSet<>(Arrays.asList(findGenre.apply("Hoạt Hình"), findGenre.apply("Phiêu Lưu"), findGenre.apply("Gia Đình"))))
                            .build();
                    movieRepo.save(hoppers);
                    log.info("🎬 Đã thêm phim mới: Hoppers");
                }

                if (movieRepo.findAll().stream().noneMatch(m -> m.getTitle().contains("Avatar"))) {
                    Movie avatar = Movie.builder()
                            .title("Avatar: Lửa Và Tro Tàn").titleEn("Avatar: Fire and Ash")
                            .description("Phần tiếp theo của bom tấn Avatar đưa khán giả trở lại hành tinh Pandora trong một chương mới đầy căng thẳng. Jake Sully và Neytiri buộc phải rời bỏ vùng đại dương yên bình để đối mặt với tộc Ash People — những Na'vi sống quanh ngọn núi lửa khổng lồ.")
                            .duration(190).releaseDate(LocalDate.now().minusDays(90)).endDate(LocalDate.now().plusDays(10))
                            .director("James Cameron").actors("Sam Worthington, Zoe Saldana, Sigourney Weaver, Michelle Yeoh")
                            .ageRating(AgeRating.C13).rating(8.7).poster("avatar_fire_and_ash.jpg")
                            .trailer("https://www.youtube.com/watch?v=nb_fFj_0rq8")
                            .status(MovieStatus.NOW_SHOWING)
                            .genres(new HashSet<>(Arrays.asList(findGenre.apply("Khoa Học Viễn Tưởng"), findGenre.apply("Hành Động"), findGenre.apply("Phiêu Lưu"))))
                            .build();
                    movieRepo.save(avatar);
                    log.info("🎬 Đã thêm phim mới: Avatar: Fire and Ash");
                }

                if (movieRepo.findAll().stream().noneMatch(m -> m.getTitle().contains("Nhiệm Vụ Bất Khả Thi"))) {
                    Movie mi = Movie.builder()
                            .title("Nhiệm Vụ Bất Khả Thi: Nghiệp Báo Cuối Cùng").titleEn("Mission: Impossible – The Final Reckoning")
                            .description("Ethan Hunt đối mặt với sứ mệnh nguy hiểm nhất trong sự nghiệp khi phải tiêu diệt Entity — một trí tuệ nhân tạo siêu cấp có khả năng kiểm soát toàn bộ mạng lưới tình báo thế giới. Tom Cruise một lần nữa thực hiện những pha hành động không thế thân đỉnh cao.")
                            .duration(169).releaseDate(LocalDate.now().minusDays(5)).endDate(LocalDate.now().plusDays(30))
                            .director("Christopher McQuarrie").actors("Tom Cruise, Hayley Atwell, Simon Pegg, Ving Rhames")
                            .ageRating(AgeRating.C13).rating(8.5).poster("mission_impossible_final.jpg")
                            .trailer("https://www.youtube.com/watch?v=fsQgc9pCyDU")
                            .status(MovieStatus.NOW_SHOWING)
                            .genres(new HashSet<>(Arrays.asList(findGenre.apply("Hành Động"), findGenre.apply("Phiêu Lưu"))))
                            .build();
                    movieRepo.save(mi);
                    log.info("🎬 Đã thêm phim mới: Mission: Impossible – The Final Reckoning");
                }

                if (movieRepo.findAll().stream().noneMatch(m -> m.getTitle().contains("Thoát Khỏi Tận Thế"))) {
                    Movie hailMary = Movie.builder()
                            .title("Thoát Khỏi Tận Thế").titleEn("Project Hail Mary")
                            .description("Tiến sĩ Ryland Grace tỉnh dậy một mình trên một con tàu vũ trụ cách Trái Đất hàng triệu dặm, không nhớ mình là ai. Anh nhận ra mình là hy vọng cuối cùng của nhân loại — sứ mệnh cứu Mặt Trời đang dần tắt lụi. Chuyển thể từ tiểu thuyết bán chạy của Andy Weir.")
                            .duration(155).releaseDate(LocalDate.now().minusDays(11)).endDate(LocalDate.now().plusDays(28))
                            .director("Phil Lord, Christopher Miller").actors("Ryan Gosling, Sandra Bullock, Kumail Nanjiani")
                            .ageRating(AgeRating.C13).rating(8.9).poster("project_hail_mary.jpg")
                            .trailer("https://www.youtube.com/watch?v=m08TxIsFTRI")
                            .status(MovieStatus.NOW_SHOWING)
                            .genres(new HashSet<>(Arrays.asList(findGenre.apply("Khoa Học Viễn Tưởng"), findGenre.apply("Phiêu Lưu"), findGenre.apply("Tâm Lý"))))
                            .build();
                    movieRepo.save(hailMary);
                    log.info("🎬 Đã thêm phim mới: Project Hail Mary");
                }

                if (movieRepo.findAll().stream().noneMatch(m -> m.getTitle().contains("Cô Dâu"))) {
                    Movie theBride = Movie.builder()
                            .title("Cô Dâu!").titleEn("The Bride!")
                            .description("Một bản tái sinh đầy nghệ thuật của câu chuyện kinh điển Frankenstein, qua góc nhìn nữ quyền đương đại. Câu chuyện xoay quanh một người phụ nữ bí ẩn được tạo ra từ những mảnh ghép của người chết, tỉnh dậy giữa thế kỷ 19 không có ký ức, chỉ có bản năng hoang dã và khát khao hiểu được ý nghĩa sự tồn tại.")
                            .duration(118).releaseDate(LocalDate.now().minusDays(25)).endDate(LocalDate.now().plusDays(15))
                            .director("Maggie Gyllenhaal").actors("Christian Bale, Jessie Buckley, Peter Sarsgaard, Penélope Cruz")
                            .ageRating(AgeRating.C16).rating(7.8).poster("the_bride.jpg")
                            .trailer("https://www.youtube.com/watch?v=IhgcUArO3Uo")
                            .status(MovieStatus.NOW_SHOWING)
                            .genres(new HashSet<>(Arrays.asList(findGenre.apply("Tâm Lý"), findGenre.apply("Kinh Dị"))))
                            .build();
                    movieRepo.save(theBride);
                    log.info("🎬 Đã thêm phim mới: The Bride!");
                }

                // Fix suất chiếu: kiểm tra từng ngày trong 5 ngày tới, nếu thiếu suất chiếu → tạo bổ sung
                List<com.cinebook.model.entity.Movie> nowShowingMovies = movieRepo.findAll().stream()
                        .filter(m -> m.getStatus() == com.cinebook.model.enums.MovieStatus.NOW_SHOWING)
                        .collect(java.util.stream.Collectors.toList());
                
                if (!nowShowingMovies.isEmpty()) {
                    List<com.cinebook.model.entity.Screen> allScreens = screenRepo.findAll();
                    if (!allScreens.isEmpty()) {
                        LocalDate today = LocalDate.now();
                        
                        // Lấy tất cả suất chiếu hiện có để check trùng
                        List<com.cinebook.model.entity.Showtime> allShowtimes = showtimeRepo.findAll();
                        
                        // Tạo set các key đã tồn tại: "movieId_screenId_date"
                        java.util.Set<String> existingKeys = allShowtimes.stream()
                                .map(st -> st.getMovie().getId() + "_" + st.getScreen().getId() + "_" + st.getStartTime().toLocalDate())
                                .collect(java.util.stream.Collectors.toSet());
                        
                        int created = 0;
                        
                        for (com.cinebook.model.entity.Screen screen : allScreens) {
                            String cinemaName = screen.getCinema().getName();
                            
                            for (int d = 0; d <= 4; d++) {
                                LocalDate targetDate = today.plusDays(d);
                                
                                if (cinemaName.contains("Vincom")) {
                                    for (com.cinebook.model.entity.Movie m : nowShowingMovies) {
                                        String key = m.getId() + "_" + screen.getId() + "_" + targetDate;
                                        if (!existingKeys.contains(key)) {
                                            ShowtimeFormat fmt = screen.getName().contains("IMAX") ? ShowtimeFormat.IMAX_2D : ShowtimeFormat.TWO_D;
                                            createShowtimes(m, screen, targetDate, showtimeRepo, fmt, ShowtimeLanguage.SUBTITLED, false);
                                            existingKeys.add(key);
                                            created++;
                                        }
                                    }
                                } else if (cinemaName.contains("Lotte")) {
                                    for (com.cinebook.model.entity.Movie m : nowShowingMovies) {
                                        String key = m.getId() + "_" + screen.getId() + "_" + targetDate;
                                        if (!existingKeys.contains(key)) {
                                            createShowtimes(m, screen, targetDate, showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, false);
                                            existingKeys.add(key);
                                            created++;
                                        }
                                    }
                                } else if (cinemaName.contains("BHD")) {
                                    for (com.cinebook.model.entity.Movie m : nowShowingMovies) {
                                        String key = m.getId() + "_" + screen.getId() + "_" + targetDate;
                                        if (!existingKeys.contains(key)) {
                                            createShowtimes(m, screen, targetDate, showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, false);
                                            existingKeys.add(key);
                                            created++;
                                        }
                                    }
                                } else {
                                    for (com.cinebook.model.entity.Movie m : nowShowingMovies) {
                                        String key = m.getId() + "_" + screen.getId() + "_" + targetDate;
                                        if (!existingKeys.contains(key)) {
                                            createShowtimes(m, screen, targetDate, showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.SUBTITLED, false);
                                            existingKeys.add(key);
                                            created++;
                                        }
                                    }
                                }
                            }
                        }
                        
                        if (created > 0) {
                            log.info("✅ Đã bổ sung {} nhóm suất chiếu mới cho {} rạp, {} phim đang chiếu (5 ngày tới)", created, allScreens.size(), nowShowingMovies.size());
                        } else {
                            log.info("📅 Suất chiếu đã đầy đủ cho 5 ngày tới.");
                        }
                    }
                }

                return;
            }

            log.info("🚀 Bắt đầu thêm dữ liệu mẫu...");

            // ===== 1. TẠO TÀI KHOẢN MẪU (4 cấp quyền) =====
            User admin = User.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("admin123"))
                    .fullName("Quản Trị Viên")
                    .email("admin@cinebook.vn")
                    .phone("0901234567")
                    .role(Role.ADMIN)
                    .build();

            User user1 = User.builder()
                    .username("nguyenvana")
                    .password(passwordEncoder.encode("123456"))
                    .fullName("Nguyễn Văn A")
                    .email("nguyenvana@gmail.com")
                    .phone("0912345678")
                    .dateOfBirth(LocalDate.of(2003, 5, 15))
                    .role(Role.USER)
                    .build();

            // MANAGER - Quản lý rạp (sẽ gán rạp sau khi tạo cinema)
            User manager = User.builder()
                    .username("quanlyrap")
                    .password(passwordEncoder.encode("manager123"))
                    .fullName("Trần Thị Manager")
                    .email("manager@cinebook.vn")
                    .phone("0923456789")
                    .role(Role.MANAGER)
                    .build();

            // STAFF - Nhân viên bán vé / soát vé
            User staff = User.builder()
                    .username("nhanvien")
                    .password(passwordEncoder.encode("staff123"))
                    .fullName("Lê Văn Staff")
                    .email("staff@cinebook.vn")
                    .phone("0934567890")
                    .role(Role.STAFF)
                    .build();

            userRepo.saveAll(List.of(admin, user1, manager, staff));
            log.info("✅ Đã tạo 4 tài khoản mẫu (4 cấp quyền)");

            // ===== 2. TẠO THỂ LOẠI PHIM =====
            Genre actionGenre = Genre.builder().name("Hành Động").build();
            Genre comedyGenre = Genre.builder().name("Hài Hước").build();
            Genre horrorGenre = Genre.builder().name("Kinh Dị").build();
            Genre romanceGenre = Genre.builder().name("Tình Cảm").build();
            Genre sciFiGenre = Genre.builder().name("Khoa Học Viễn Tưởng").build();
            Genre animationGenre = Genre.builder().name("Hoạt Hình").build();
            Genre dramaGenre = Genre.builder().name("Tâm Lý").build();
            Genre warGenre = Genre.builder().name("Chiến Tranh").build();
            Genre adventureGenre = Genre.builder().name("Phiêu Lưu").build();
            Genre familyGenre = Genre.builder().name("Gia Đình").build();
            Genre adultGenre = Genre.builder().name("18+").build();

            genreRepo.saveAll(List.of(
                    actionGenre, comedyGenre, horrorGenre, romanceGenre,
                    sciFiGenre, animationGenre, dramaGenre,
                    warGenre, adventureGenre, familyGenre, adultGenre
            ));
            log.info("✅ Đã tạo 11 thể loại phim");

            // ===== 3. TẠO RẠP PHIM =====
            Cinema cgvVincom = Cinema.builder()
                    .name("CGV Vincom Center")
                    .address("72 Lê Thánh Tôn, Quận 1")
                    .city("Hồ Chí Minh")
                    .phone("1900 6017")
                    .build();

            Cinema cgvAeonMall = Cinema.builder()
                    .name("CGV Aeon Mall")
                    .address("30 Bờ Bao Tân Thắng, Quận Tân Phú")
                    .city("Hồ Chí Minh")
                    .phone("1900 6017")
                    .build();

            Cinema lotteCinema = Cinema.builder()
                    .name("Lotte Cinema Cantavil")
                    .address("1 Đường Song Hành, An Phú, Quận 2")
                    .city("Hồ Chí Minh")
                    .phone("1900 0099")
                    .build();

            Cinema galaxyCinema = Cinema.builder()
                    .name("Galaxy Nguyễn Du")
                    .address("116 Nguyễn Du, Quận 1")
                    .city("Hồ Chí Minh")
                    .phone("1900 2224")
                    .build();

            Cinema bhdStar = Cinema.builder()
                    .name("BHD Star Phạm Hùng")
                    .address("Tầng 4, TTTM Satra, 190 Phạm Hùng, Quận 8")
                    .city("Hồ Chí Minh")
                    .phone("1900 2099")
                    .build();

            cinemaRepo.saveAll(List.of(cgvVincom, cgvAeonMall, lotteCinema, galaxyCinema, bhdStar));
            log.info("✅ Đã tạo 5 rạp phim");

            // Gán MANAGER quản lý CGV Vincom Center
            manager.setManagedCinema(cgvVincom);
            userRepo.save(manager);

            // ===== 4. TẠO PHÒNG CHIẾU + GHẾ =====
            // CGV Vincom: 2 phòng
            Screen vincomP1 = Screen.builder().cinema(cgvVincom).name("Phòng 1").totalSeats(80).type(ScreenType.STANDARD_2D).build();
            Screen vincomIMAX = Screen.builder().cinema(cgvVincom).name("Phòng IMAX").totalSeats(120).type(ScreenType.IMAX).build();
            // CGV Aeon: 1 phòng
            Screen aeonP1 = Screen.builder().cinema(cgvAeonMall).name("Phòng 1").totalSeats(80).type(ScreenType.STANDARD_2D).build();
            // Lotte: 1 phòng
            Screen lotteP1 = Screen.builder().cinema(lotteCinema).name("Phòng 1").totalSeats(80).type(ScreenType.STANDARD_2D).build();
            // Galaxy: 1 phòng
            Screen galaxyP1 = Screen.builder().cinema(galaxyCinema).name("Phòng 1").totalSeats(80).type(ScreenType.STANDARD_2D).build();
            // BHD: 1 phòng
            Screen bhdP1 = Screen.builder().cinema(bhdStar).name("Phòng 1").totalSeats(80).type(ScreenType.STANDARD_2D).build();

            screenRepo.saveAll(List.of(vincomP1, vincomIMAX, aeonP1, lotteP1, galaxyP1, bhdP1));

            // Tạo ghế cho tất cả phòng
            createSeatsForScreen(vincomP1, seatRepo);
            createSeatsForScreen(vincomIMAX, seatRepo);
            createSeatsForScreen(aeonP1, seatRepo);
            createSeatsForScreen(lotteP1, seatRepo);
            createSeatsForScreen(galaxyP1, seatRepo);
            createSeatsForScreen(bhdP1, seatRepo);
            log.info("✅ Đã tạo phòng chiếu + ghế cho 5 rạp (bao gồm IMAX)");

            // ===== 5. TẠO PHIM MẪU =====


            // ===== PHIM 1: Avengers: Chiến Tranh Vô Cực =====
            Movie movie1 = Movie.builder()
                    .title("Avengers: Chiến Tranh Vô Cực")
                    .titleEn("Avengers: Infinity War")
                    .description("Biệt đội siêu anh hùng Avengers đối đầu với Thanos trong trận chiến quyết định số phận vũ trụ. Đây là thử thách lớn nhất từ trước đến nay khi họ phải chấp nhận những hy sinh đau đớn để ngăn chặn âm mưu xóa sổ một nửa sự sống. Liệu lòng quả cảm có đủ để đối đầu với sức mạnh tuyệt đối từ các Viên đá Vô cực?")
                    .duration(149)
                    .releaseDate(LocalDate.now().minusDays(5))
                    .endDate(LocalDate.now().plusDays(25))
                    .director("Anthony Russo, Joe Russo")
                    .actors("Robert Downey Jr., Chris Hemsworth, Scarlett Johansson")
                    .ageRating(AgeRating.C13)
                    .rating(8.5)
                    .poster("avengers_new.jpg")
                    .trailer("https://www.youtube.com/watch?v=6ZfuNTqbHE8")
                    .status(MovieStatus.NOW_SHOWING)
                    .genres(new HashSet<>(Arrays.asList(actionGenre, sciFiGenre)))
                    .build();



            // ===== PHIM 2: Quỷ Nhập Tràng =====
            Movie movie2 = Movie.builder()
                    .title("Quỷ Nhập Tràng")
                    .titleEn("The Exorcist: Believer")
                    .description("Hai cô bé mất tích 3 ngày trong rừng và trở về với những biểu hiện kỳ lạ. Sự sợ hãi bao trùm lên gia đình khi họ nhận ra một thế lực quỷ dữ hung hãn đã trú ngụ bên trong cơ thể những đứa trẻ. Cuộc chiến giành giật linh hồn bắt đầu, đẩy niềm tin của những người làm cha làm mẹ vào ngõ cụt.")
                    .duration(111)
                    .releaseDate(LocalDate.now().minusDays(3))
                    .endDate(LocalDate.now().plusDays(27))
                    .director("David Gordon Green")
                    .actors("Leslie Odom Jr., Ellen Burstyn")
                    .ageRating(AgeRating.C18)
                    .rating(7.2)
                    .poster("quy_nhap_trang_new.jpg")
                    .trailer("https://www.youtube.com/watch?v=zO18gS2BDfw")
                    .status(MovieStatus.NOW_SHOWING)
                    .genres(new HashSet<>(Arrays.asList(horrorGenre)))
                    .build();



            // ===== PHIM 3: Doraemon: Nobita và Bản Giao Hưởng Địa Cầu =====
            Movie movie3 = Movie.builder()
                    .title("Doraemon: Nobita và Bản Giao Hưởng Địa Cầu")
                    .titleEn("Doraemon: Nobita's Earth Symphony")
                    .description("Doraemon và nhóm bạn phiêu lưu cùng âm nhạc để cứu Trái Đất. Hành trình đến với cung điện Farre giúp cả nhóm hiểu rằng âm nhạc không chỉ là những giai điệu, mà còn là sợi dây kết nối trái tim. Những người bạn nhỏ phải học cách hòa tấu cùng nhau để tạo nên sức mạnh đẩy lùi thế lực đen tối đang đe dọa hành tinh.")
                    .duration(115)
                    .releaseDate(LocalDate.now().plusDays(10))
                    .director("Kazuaki Imai")
                    .actors("Wasabi Mizuta, Megumi Ohara")
                    .ageRating(AgeRating.P)
                    .poster("doraemon.png")
                    .trailer("https://www.youtube.com/watch?v=Yug8gbDd5EQ") // CGV Cinemas Vietnam
                    .status(MovieStatus.COMING_SOON)
                    .genres(new HashSet<>(Arrays.asList(animationGenre)))
                    .build();



            // ===== PHIM 4: Lật Mặt 7: Một Điều Ước =====
            Movie movie4 = Movie.builder()
                    .title("Lật Mặt 7: Một Điều Ước")
                    .titleEn("Face Off 7: A Wish")
                    .description("Câu chuyện gia đình cảm động về tình yêu thương, sự hy sinh và một điều ước giản dị nhưng đầy ý nghĩa. Phim khai thác sâu vào tâm lý của những người con xa quê và nỗi lòng chờ đợi khắc khoải của người mẹ già nơi quê nhà. Một tác phẩm lấy đi nước mắt khi nhắc nhở chúng ta về giá trị của sự sum vầy trong cuộc sống hối hả.")
                    .duration(132)
                    .releaseDate(LocalDate.now().minusDays(2))
                    .endDate(LocalDate.now().plusDays(28))
                    .director("Lý Hải")
                    .actors("Trấn Thành, Lý Hải, Kiều Minh Tuấn, Huy Khánh")
                    .ageRating(AgeRating.P)
                    .rating(8.0)
                    .poster("lat_mat_7.png")
                    .trailer("https://www.youtube.com/watch?v=d1ZHdosjNX8") // Ly Hai Production
                    .status(MovieStatus.NOW_SHOWING)
                    .genres(new HashSet<>(Arrays.asList(dramaGenre, comedyGenre)))
                    .build();


            // ===== PHIM 5: Mai =====  
            Movie movie5 = Movie.builder()
                    .title("Mai")
                    .titleEn("Mai")
                    .description("Câu chuyện tình yêu và cuộc đời của Mai - một cô gái massage với những nỗi đau giấu kín. Dù khao khát một hạnh phúc bình dị, nhưng bóng tối từ quá khứ và định kiến xã hội luôn tìm cách bủa vây lấy cô. Phim là bản nhạc buồn nhưng đầy tính nhân văn về nỗ lực tìm lại bản thân và ý nghĩa của sự tha thứ.")
                    .duration(131)
                    .releaseDate(LocalDate.now().minusDays(7))
                    .endDate(LocalDate.now().plusDays(20))
                    .director("Trấn Thành")
                    .actors("Phương Anh Đào, Tuấn Trần, Trấn Thành, NSƯT Hồng Đào")
                    .ageRating(AgeRating.C16)
                    .rating(7.8)
                    .poster("mai.png")
                    .trailer("https://www.youtube.com/watch?v=EX6clvId19s") // Trấn Thành Town
                    .status(MovieStatus.NOW_SHOWING)
                    .genres(new HashSet<>(Arrays.asList(romanceGenre, dramaGenre)))
                    .build();

            // ===== PHIM 6: Thỏ Ơi!! =====
            Movie movie6 = Movie.builder()
                    .title("Thỏ Ơi!!")
                    .titleEn("Little Rabbit")
                    .description("Câu chuyện tình yêu đầy che giấu, hoài nghi và cám dỗ, lấy cảm hứng từ những câu chuyện có thật. Phim điện ảnh thứ 4 của đạo diễn Trấn Thành, hứa hẹn nhiều bất ngờ và cảm xúc. Mỗi nhân vật đều mang trong mình một bí mật riêng, khiến ranh giới giữa sự thật và dối lừa trở nên mong manh hơn bao giờ hết. Liệu tình yêu chân thành có đủ sức mạnh để vượt qua những cạm bẫy nghiệt ngã của số phận?")
                    .duration(128)
                    .releaseDate(LocalDate.now().minusDays(1))
                    .endDate(LocalDate.now().plusDays(30))
                    .director("Trấn Thành")
                    .actors("LyLy, Phao, Văn Mai Hương, Trấn Thành")
                    .ageRating(AgeRating.C16)
                    .rating(8.2)
                    .poster("tho_oi.png")
                    .trailer("https://www.youtube.com/watch?v=aJOXdRSj91g") // Trấn Thành Town
                    .status(MovieStatus.NOW_SHOWING)
                    .genres(new HashSet<>(Arrays.asList(romanceGenre, dramaGenre)))
                    .build();

            // ===== PHIM 7: 365 Days =====
            Movie movie7 = Movie.builder()
                    .title("365 Days")
                    .titleEn("365 Dni")
                    .description("Laura bị bắt cóc bởi tay mafia người Ý Massimo. Anh ta cho cô 365 ngày để yêu anh. Một câu chuyện tình yêu đầy đam mê, nguy hiểm và cám dỗ giữa thế giới tội phạm. Sự giằng xé giữa khao khát tự do và sức hút mãnh liệt từ kẻ bắt cóc đẩy Laura vào một trò chơi tình ái đầy mạo hiểm. Những bí mật đen tối của giới mafia dần hé lộ, đe dọa đến cả mạng sống của hai người.")
                    .duration(114)
                    .releaseDate(LocalDate.now().minusDays(4))
                    .endDate(LocalDate.now().plusDays(20))
                    .director("Barbara Bialowas, Tomasz Mandes")
                    .actors("Anna-Maria Sieklucka, Michele Morrone")
                    .ageRating(AgeRating.C18)
                    .rating(6.5)
                    .poster("365days.png")
                    .trailer("https://www.youtube.com/watch?v=pyM3z73oMAk") // Netflix Official
                    .status(MovieStatus.NOW_SHOWING)
                    .genres(new HashSet<>(Arrays.asList(romanceGenre, adultGenre, dramaGenre)))
                    .build();

            // ===== PHIM 8: Fast & Furious 7 =====
            Movie movie8 = Movie.builder()
                    .title("Fast & Furious 7")
                    .titleEn("Furious 7")
                    .description("Dominic Toretto và đồng đội đối đầu với Deckard Shaw - kẻ khát máu muốn trả thù cho em trai. Cuộc rượt đuổi tốc độ mãn nhãn từ Los Angeles đến Abu Dhabi. Vượt lên trên những màn đua xe nghẹt thở là thông điệp thiêng liêng về tình anh em và gia đình. Đây là lời tri ân đầy cảm xúc dành cho Paul Walker, khép lại một hành trình huyền thoại của nhân vật Brian O'Conner.")
                    .duration(137)
                    .releaseDate(LocalDate.now().minusDays(3))
                    .endDate(LocalDate.now().plusDays(25))
                    .director("James Wan")
                    .actors("Vin Diesel, Paul Walker, Dwayne Johnson, Jason Statham")
                    .ageRating(AgeRating.C13)
                    .rating(8.1)
                    .poster("fast_and_furious7.png")
                    .trailer("https://www.youtube.com/watch?v=Skpu5HaVkOc")
                    .status(MovieStatus.NOW_SHOWING)
                    .genres(new HashSet<>(Arrays.asList(actionGenre, adventureGenre)))
                    .build();

            // ===== PHIM 9: Mưa Đỏ =====
            Movie movie9 = Movie.builder()
                    .title("Mưa Đỏ")
                    .titleEn("Red Rain")
                    .description("Lấy cảm hứng từ sự kiện 81 ngày đêm chiến đấu tại Thành Cổ Quảng Trị năm 1972, phim tái hiện câu chuyện chiến đấu kiên cường bảo vệ Tổ quốc. Giữa mưa bom bão đạn, những người lính trẻ vẫn giữ vững lý tưởng và tình yêu nồng cháy dành cho quê hương. Phim không chỉ là bản hùng ca về lòng dũng cảm mà còn là sự tri ân sâu sắc đến những người đã ngã xuống vì độc lập tự do.")
                    .duration(145)
                    .releaseDate(LocalDate.now().plusDays(5))
                    .director("Điện ảnh Quân đội Nhân dân")
                    .actors("NSND Trần Lực, Bình Minh, Quang Sự")
                    .ageRating(AgeRating.C16)
                    .poster("mua_do.png")
                    .trailer("https://www.youtube.com/watch?v=BD6PoZJdt_M") // Galaxy Studio
                    .status(MovieStatus.COMING_SOON)
                    .genres(new HashSet<>(Arrays.asList(warGenre, dramaGenre, actionGenre)))
                    .build();

            // ===== PHIM 10: Làm Giàu Với Ma =====
            Movie movie10 = Movie.builder()
                    .title("Làm Giàu Với Ma 2: Cuộc Chiến Hột Xoàn")
                    .titleEn("Get Rich With Ghosts 2")
                    .description("Hành trình đầy bi hài của năm người với những toan tính khác nhau nhằm đưa thi thể minh tinh Anh Thư về quê nhà. Đổi lại, hồn ma của cô hứa trả cho họ chiếc nhẫn kim cương trị giá 9 tỷ đồng. Những tình huống dở khóc dở cười liên tục xảy ra khi lòng tham và sự sợ hãi đan xen. Qua đó, bộ phim gửi gắm bài học nhẹ nhàng về giá trị đạo đức và ý nghĩa của sự lương thiện trong cuộc sống.")
                    .duration(120)
                    .releaseDate(LocalDate.now().minusDays(1))
                    .endDate(LocalDate.now().plusDays(28))
                    .director("Nhật Trung")
                    .actors("NSƯT Hoài Linh, Tuấn Trần, Diệp Bảo Ngọc, Võ Tấn Phát")
                    .ageRating(AgeRating.P)
                    .rating(7.5)
                    .poster("lam_giau_voi_ma.png")
                    .trailer("https://www.youtube.com/watch?v=GAV25aB_1KE") // CGV Cinemas Vietnam
                    .status(MovieStatus.NOW_SHOWING)
                    .genres(new HashSet<>(Arrays.asList(comedyGenre, horrorGenre, familyGenre)))
                    .build();

            // ===== PHIM 11: Hoppers (Disney/Pixar 2026) =====
            Movie movie11 = Movie.builder()
                    .title("Hoppers: Thế Giới Song Song")
                    .titleEn("Hoppers")
                    .description("Bộ phim hoạt hình mới nhất của Disney/Pixar kể về Mabel, một cô bé 11 tuổi tình cờ phát hiện ra khả năng nhảy qua các chiều không gian song song. Trong hành trình kỳ diệu xuyên qua những thế giới rực rỡ sắc màu và kỳ lạ, Mabel gặp gỡ những phiên bản khác nhau của chính mình và gia đình. Cô bé phải học cách chấp nhận con người thật của mình trước khi các chiều không gian sụp đổ vĩnh viễn. Một câu chuyện cảm động về bản sắc, gia đình và sức mạnh của sự khác biệt.")
                    .duration(105)
                    .releaseDate(LocalDate.now().minusDays(25))
                    .endDate(LocalDate.now().plusDays(20))
                    .director("Dan Scanlon")
                    .actors("Chloe East, Maya Rudolph, Bobby Moynihan")
                    .ageRating(AgeRating.P)
                    .rating(8.3)
                    .poster("hoppers.jpg")
                    .trailer("https://www.youtube.com/watch?v=PypDSyIRRSs")
                    .status(MovieStatus.NOW_SHOWING)
                    .genres(new HashSet<>(Arrays.asList(animationGenre, adventureGenre, familyGenre)))
                    .build();

            // ===== PHIM 12: Avatar: Fire and Ash (2025) =====
            Movie movie12 = Movie.builder()
                    .title("Avatar: Lửa Và Tro Tàn")
                    .titleEn("Avatar: Fire and Ash")
                    .description("Phần tiếp theo của bom tấn Avatar đưa khán giả trở lại hành tinh Pandora trong một chương mới đầy căng thẳng. Jake Sully và Neytiri buộc phải rời bỏ vùng đại dương yên bình để đối mặt với tộc Ash People — những Na'vi sống quanh ngọn núi lửa khổng lồ, tôn thờ sức mạnh hủy diệt của lửa. Khi quân đội RDA quay lại với công nghệ vũ khí sinh học tối tân, cuộc chiến bảo vệ Pandora bước vào giai đoạn khốc liệt nhất, đặt ra câu hỏi về ranh giới giữa sự sống và cái chết.")
                    .duration(190)
                    .releaseDate(LocalDate.now().minusDays(90))
                    .endDate(LocalDate.now().plusDays(10))
                    .director("James Cameron")
                    .actors("Sam Worthington, Zoe Saldana, Sigourney Weaver, Michelle Yeoh")
                    .ageRating(AgeRating.C13)
                    .rating(8.7)
                    .poster("avatar_fire_and_ash.jpg")
                    .trailer("https://www.youtube.com/watch?v=nb_fFj_0rq8")
                    .status(MovieStatus.NOW_SHOWING)
                    .genres(new HashSet<>(Arrays.asList(sciFiGenre, actionGenre, adventureGenre)))
                    .build();

            // ===== PHIM 13: Mission: Impossible – The Final Reckoning (2025) =====
            Movie movie13 = Movie.builder()
                    .title("Nhiệm Vụ Bất Khả Thi: Nghiệp Báo Cuối Cùng")
                    .titleEn("Mission: Impossible – The Final Reckoning")
                    .description("Ethan Hunt đối mặt với sứ mệnh nguy hiểm nhất trong sự nghiệp khi phải tiêu diệt Entity — một trí tuệ nhân tạo siêu cấp có khả năng kiểm soát toàn bộ mạng lưới tình báo thế giới. Cuộc rượt đuổi nghẹt thở từ đáy đại dương đến đỉnh tàu ngầm hạt nhân, từ sa mạc Sahara đến thành phố London. Tom Cruise một lần nữa thực hiện những pha hành động không thế thân đỉnh cao, khép lại hành trình huyền thoại kéo dài gần 3 thập kỷ của đặc vụ bất tử Ethan Hunt.")
                    .duration(169)
                    .releaseDate(LocalDate.now().minusDays(5))
                    .endDate(LocalDate.now().plusDays(30))
                    .director("Christopher McQuarrie")
                    .actors("Tom Cruise, Hayley Atwell, Simon Pegg, Ving Rhames, Vanessa Kirby")
                    .ageRating(AgeRating.C13)
                    .rating(8.5)
                    .poster("mission_impossible_final.jpg")
                    .trailer("https://www.youtube.com/watch?v=fsQgc9pCyDU")
                    .status(MovieStatus.NOW_SHOWING)
                    .genres(new HashSet<>(Arrays.asList(actionGenre, adventureGenre)))
                    .build();

            // ===== PHIM 14: Project Hail Mary (2026) =====
            Movie movie14 = Movie.builder()
                    .title("Thoát Khỏi Tận Thế")
                    .titleEn("Project Hail Mary")
                    .description("Tiến sĩ Ryland Grace tỉnh dậy một mình trên một con tàu vũ trụ cách Trái Đất hàng triệu dặm, không nhớ mình là ai hay tại sao mình ở đây. Dần dần, anh nhận ra mình là hy vọng cuối cùng của nhân loại — sứ mệnh tìm cách cứu Mặt Trời đang dần tắt lụi. Bất ngờ, Ryland phát hiện một sinh vật ngoài hành tinh thân thiện tên Rocky trên tàu, và hai người bạn từ hai nền văn minh khác nhau phải hợp tác để giải cứu cả hai thế giới của họ. Chuyển thể từ tiểu thuyết bán chạy của Andy Weir.")
                    .duration(155)
                    .releaseDate(LocalDate.now().minusDays(11))
                    .endDate(LocalDate.now().plusDays(28))
                    .director("Phil Lord, Christopher Miller")
                    .actors("Ryan Gosling, Sandra Bullock, Kumail Nanjiani")
                    .ageRating(AgeRating.C13)
                    .rating(8.9)
                    .poster("project_hail_mary.jpg")
                    .trailer("https://www.youtube.com/watch?v=m08TxIsFTRI")
                    .status(MovieStatus.NOW_SHOWING)
                    .genres(new HashSet<>(Arrays.asList(sciFiGenre, adventureGenre, dramaGenre)))
                    .build();

            // ===== PHIM 15: The Bride! (2026) =====
            Movie movie15 = Movie.builder()
                    .title("Cô Dâu!")
                    .titleEn("The Bride!")
                    .description("Một bản tái sinh đầy nghệ thuật của câu chuyện kinh điển Frankenstein, qua góc nhìn nữ quyền đương đại. Câu chuyện xoay quanh một người phụ nữ bí ẩn được tạo ra từ những mảnh ghép của người chết bởi bàn tay của một nhà khoa học điên cuồng. Cô tỉnh dậy giữa thế kỷ 19, không có ký ức, không có quá khứ, chỉ có bản năng hoang dã và khát khao hiểu được ý nghĩa sự tồn tại của mình. Phim là cuộc hành trình tìm kiếm bản thân đầy ám ảnh, thơ mộng và rùng rợn qua châu Âu cổ đại.")
                    .duration(118)
                    .releaseDate(LocalDate.now().minusDays(25))
                    .endDate(LocalDate.now().plusDays(15))
                    .director("Maggie Gyllenhaal")
                    .actors("Christian Bale, Jessie Buckley, Peter Sarsgaard, Penélope Cruz")
                    .ageRating(AgeRating.C16)
                    .rating(7.8)
                    .poster("the_bride.jpg")
                    .trailer("https://www.youtube.com/watch?v=IhgcUArO3Uo")
                    .status(MovieStatus.NOW_SHOWING)
                    .genres(new HashSet<>(Arrays.asList(dramaGenre, horrorGenre)))
                    .build();

            movieRepo.saveAll(List.of(movie1, movie2, movie3, movie4, movie5, movie6, movie7, movie8, movie9, movie10, movie11, movie12, movie13, movie14, movie15));
            log.info("✅ Đã tạo 15 phim mẫu");

            // ===== 6. TẠO SUẤT CHIẾU - PHÂN BỔ KHÁC NHAU THEO RẠP =====
            LocalDate today = LocalDate.now();

            // CGV Vincom: Avengers + Quỷ Nhập Tràng + Mai (2D + 3D + IMAX)
            for (int d = 0; d <= 4; d++) {
                createShowtimes(movie1, vincomP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.SUBTITLED, false);
                createShowtimes(movie1, vincomIMAX, today.plusDays(d), showtimeRepo, ShowtimeFormat.IMAX_2D, ShowtimeLanguage.SUBTITLED, false);
                createShowtimes(movie2, vincomP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, false);
                createShowtimes(movie5, vincomP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, false);
            }

            // CGV Aeon: Avengers + Lật Mặt 7
            for (int d = 0; d <= 4; d++) {
                createShowtimes(movie1, aeonP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.THREE_D, ShowtimeLanguage.SUBTITLED, false);
                createShowtimes(movie4, aeonP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, false);
            }

            // Lotte: Quỷ Nhập Tràng + Mai + Lật Mặt 7
            for (int d = 0; d <= 4; d++) {
                createShowtimes(movie2, lotteP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.SUBTITLED, false);
                createShowtimes(movie5, lotteP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, false);
                createShowtimes(movie4, lotteP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, false);
            }

            // Galaxy: Avengers + Mai + Fast & Furious 7
            for (int d = 0; d <= 4; d++) {
                createShowtimes(movie1, galaxyP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.SUBTITLED, false);
                createShowtimes(movie5, galaxyP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, false);
                createShowtimes(movie8, galaxyP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.THREE_D, ShowtimeLanguage.SUBTITLED, false);
            }

            // BHD: Lật Mặt 7 + Quỷ Nhập Tràng + Thỏ Ơi
            for (int d = 0; d <= 4; d++) {
                createShowtimes(movie4, bhdP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, false);
                createShowtimes(movie2, bhdP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.SUBTITLED, false);
                createShowtimes(movie6, bhdP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, false);
            }

            // Thêm suất chiếu cho 5 phim mới ở các rạp
            // CGV Vincom: thêm 365 Days + Làm Giàu Với Ma (format đa dạng)
            for (int d = 0; d <= 4; d++) {
                createShowtimes(movie7, vincomP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.SUBTITLED, false);
                createShowtimes(movie10, vincomP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, false);
                createShowtimes(movie10, vincomIMAX, today.plusDays(d), showtimeRepo, ShowtimeFormat.IMAX_2D, ShowtimeLanguage.DUBBED, false);
            }

            // CGV Aeon: thêm Fast & Furious 7 + Thỏ Ơi
            for (int d = 0; d <= 4; d++) {
                createShowtimes(movie8, aeonP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.SUBTITLED, false);
                createShowtimes(movie6, aeonP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, false);
            }

            // Lotte: thêm 365 Days + Làm Giàu Với Ma
            for (int d = 0; d <= 4; d++) {
                createShowtimes(movie7, lotteP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.SUBTITLED, false);
                createShowtimes(movie10, lotteP1, today.plusDays(d), showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, false);
            }

            log.info("✅ Đã tạo suất chiếu cho 5 rạp (10 phim phân bổ đa dạng, đa format)");

            // ===== PRE-SALE: SUẤT CHIẾU ĐẶT TRƯỚC CHO PHIM SẮP CHIẾU =====
            // Doraemon (movie3) - phim sắp chiếu
            LocalDate doraemonRelease = movie3.getReleaseDate();
            createShowtimes(movie3, vincomP1, doraemonRelease, showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, true);
            createShowtimes(movie3, vincomIMAX, doraemonRelease, showtimeRepo, ShowtimeFormat.IMAX_2D, ShowtimeLanguage.DUBBED, true);
            createShowtimes(movie3, aeonP1, doraemonRelease, showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, true);
            createShowtimes(movie3, lotteP1, doraemonRelease, showtimeRepo, ShowtimeFormat.THREE_D, ShowtimeLanguage.DUBBED, true);
            createShowtimes(movie3, galaxyP1, doraemonRelease, showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, true);
            createShowtimes(movie3, vincomP1, doraemonRelease.plusDays(1), showtimeRepo, ShowtimeFormat.THREE_D, ShowtimeLanguage.DUBBED, true);
            createShowtimes(movie3, vincomIMAX, doraemonRelease.plusDays(1), showtimeRepo, ShowtimeFormat.IMAX_3D, ShowtimeLanguage.DUBBED, true);

            // Mưa Đỏ (movie9) - phim sắp chiếu
            LocalDate muaDoRelease = movie9.getReleaseDate();
            createShowtimes(movie9, vincomP1, muaDoRelease, showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, true);
            createShowtimes(movie9, vincomIMAX, muaDoRelease, showtimeRepo, ShowtimeFormat.IMAX_2D, ShowtimeLanguage.DUBBED, true);
            createShowtimes(movie9, aeonP1, muaDoRelease, showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, true);
            createShowtimes(movie9, bhdP1, muaDoRelease, showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, true);
            createShowtimes(movie9, galaxyP1, muaDoRelease, showtimeRepo, ShowtimeFormat.THREE_D, ShowtimeLanguage.DUBBED, true);
            createShowtimes(movie9, lotteP1, muaDoRelease, showtimeRepo, ShowtimeFormat.TWO_D, ShowtimeLanguage.DUBBED, true);

            log.info("✅ Đã tạo suất chiếu đặt trước (Pre-Sale) cho phim: Doraemon, Mưa Đỏ");

            // ===== 7. TẠO COMBO BẮP NƯỚC =====
            Combo combo1 = Combo.builder()
                    .name("Combo Solo")
                    .description("1 Bắp Ngọt Lớn + 1 Nước Ngọt Lớn")
                    .price(new BigDecimal("89000"))
                    .build();

            Combo combo2 = Combo.builder()
                    .name("Combo Couple")
                    .description("1 Bắp Ngọt Lớn + 2 Nước Ngọt Lớn")
                    .price(new BigDecimal("109000"))
                    .build();

            Combo combo3 = Combo.builder()
                    .name("Combo Family")
                    .description("2 Bắp Ngọt Lớn + 4 Nước Ngọt Lớn")
                    .price(new BigDecimal("199000"))
                    .build();

            comboRepo.saveAll(List.of(combo1, combo2, combo3));
            log.info("✅ Đã tạo 3 combo bắp nước");

            // ===== 8. TẠO MÃ KHUYẾN MÃI MẪU =====
            Promotion promo1 = Promotion.builder()
                    .code("SALE20")
                    .name("Giảm 20% - Tháng 3")
                    .description("Giảm 20% tổng hóa đơn, tối đa 50.000₫")
                    .discountPercent(new BigDecimal("20"))
                    .maxDiscount(new BigDecimal("50000"))
                    .startDate(LocalDate.now().minusDays(10))
                    .endDate(LocalDate.now().plusDays(30))
                    .usageLimit(100)
                    .build();

            Promotion promo2 = Promotion.builder()
                    .code("WELCOME50K")
                    .name("Chào mừng thành viên mới")
                    .description("Giảm 50.000₫ cho đơn từ 100.000₫")
                    .discountPercent(new BigDecimal("100"))
                    .maxDiscount(new BigDecimal("50000"))
                    .startDate(LocalDate.now().minusDays(5))
                    .endDate(LocalDate.now().plusDays(60))
                    .usageLimit(500)
                    .build();

            Promotion promo3 = Promotion.builder()
                    .code("CINEBOOK10")
                    .name("CineBook Fan - Giảm 10%")
                    .description("Giảm 10% không giới hạn")
                    .discountPercent(new BigDecimal("10"))
                    .maxDiscount(null)
                    .startDate(LocalDate.now())
                    .endDate(LocalDate.now().plusDays(90))
                    .usageLimit(null)
                    .build();

            promotionRepo.saveAll(List.of(promo1, promo2, promo3));
            log.info("✅ Đã tạo 3 mã khuyến mãi mẫu: SALE20, WELCOME50K, CINEBOOK10");

            log.info("🎉 Hoàn tất thêm dữ liệu mẫu! Ứng dụng sẵn sàng.");
            log.info("👤 ADMIN:   admin / admin123     → /admin/dashboard");
            log.info("👤 MANAGER: quanlyrap / manager123 → /manager/dashboard");
            log.info("👤 STAFF:   nhanvien / staff123   → /staff/dashboard");
            log.info("👤 USER:    nguyenvana / 123456   → Trang chủ");
            log.info("🎫 MÃ GIẢM GIÁ: SALE20 | WELCOME50K | CINEBOOK10");
        };
    }

    /**
     * Tạo ghế cho 1 phòng chiếu
     * 
     * Sơ đồ ghế:
     * - Hàng A-E: Ghế thường (STANDARD)
     * - Hàng F-G: Ghế VIP
     * - Hàng H:   Ghế đôi (COUPLE) - 5 ghế đôi
     */
    private void createSeatsForScreen(Screen screen, SeatRepository seatRepo) {
        String[] rows = {"A", "B", "C", "D", "E", "F", "G", "H"};

        for (String row : rows) {
            // Xác định loại ghế theo hàng
            SeatType seatType;
            int seatsInRow;

            if (row.compareTo("F") >= 0 && row.compareTo("G") <= 0) {
                seatType = SeatType.VIP;    // Hàng F-G: VIP
                seatsInRow = 10;
            } else if (row.equals("H")) {
                seatType = SeatType.COUPLE; // Hàng H: Ghế đôi
                seatsInRow = 5;             // 5 cặp ghế đôi
            } else {
                seatType = SeatType.STANDARD; // Hàng A-E: Thường
                seatsInRow = 10;
            }

            for (int i = 1; i <= seatsInRow; i++) {
                Seat seat = Seat.builder()
                        .screen(screen)
                        .rowName(row)
                        .seatNumber(i)
                        .type(seatType)
                        .build();
                seatRepo.save(seat);
            }
        }
    }

    /**
     * Tạo suất chiếu cho 1 phim trong ngày (với format + language)
     * 
     * Tạo 3 suất: 10:00, 14:30, 19:00
     * Giá vé theo format CGV:
     * - 2D: 75.000₫ | 3D: 100.000₫ | IMAX 2D: 135.000₫
     * - IMAX 3D: 150.000₫ | 4DX: 160.000₫ | Cine&Forêt: 165.000₫
     */
    private void createShowtimes(Movie movie, Screen screen, LocalDate date,
                                  ShowtimeRepository showtimeRepo,
                                  com.cinebook.model.enums.ShowtimeFormat format,
                                  com.cinebook.model.enums.ShowtimeLanguage language,
                                  boolean isPreSale) {
        int[][] times = {{10, 0}, {14, 30}, {19, 0}, {21, 30}}; // Giờ bắt đầu

        // Giá cơ bản theo format (kiểu CGV)
        BigDecimal basePrice = switch (format) {
            case TWO_D -> new BigDecimal("75000");
            case THREE_D -> new BigDecimal("100000");
            case IMAX_2D -> new BigDecimal("135000");
            case IMAX_3D -> new BigDecimal("150000");
            case FOUR_DX -> new BigDecimal("160000");
            case SCREENX -> new BigDecimal("120000");
            case CINE_FOREST -> new BigDecimal("165000");
            case STARIUM -> new BigDecimal("140000");
            case GOLD_CLASS -> new BigDecimal("225000");
        };

        for (int[] time : times) {
            LocalDateTime startTime = date.atTime(time[0], time[1]);
            LocalDateTime endTime = startTime.plusMinutes(movie.getDuration() + 15); // +15 phút dọn phòng

            Showtime showtime = Showtime.builder()
                    .movie(movie)
                    .screen(screen)
                    .startTime(startTime)
                    .endTime(endTime)
                    .basePrice(basePrice)
                    .format(format)
                    .language(language)
                    .isPreSale(isPreSale)
                    .build();

            showtimeRepo.save(showtime);
        }
    }
}

