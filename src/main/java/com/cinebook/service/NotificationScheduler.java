package com.cinebook.service;

import com.cinebook.model.entity.Movie;
import com.cinebook.model.entity.Notification;
import com.cinebook.model.entity.Showtime;
import com.cinebook.model.entity.User;
import com.cinebook.model.enums.MovieStatus;
import com.cinebook.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * NotificationScheduler - Tự động gửi thông báo đẩy cho người dùng
 * 
 * Các loại thông báo tự động:
 * 1. PHIM MỚI RA MẮT: Khi phim chuyển từ COMING_SOON → NOW_SHOWING
 * 2. VÉ SẮP HẾT: Khi suất chiếu còn dưới 10 ghế trống
 * 3. NHẮC LỊCH CHIẾU: Nhắc user trước 2 tiếng khi suất chiếu sắp bắt đầu
 * 4. PHIM SẮP CHIẾU: Thông báo phim mới sắp ra rạp
 */
// TẠM TẮT - scheduled tasks gây nghẽn DB connections
// @Service
@Slf4j
@RequiredArgsConstructor
public class NotificationScheduler {

    private final NotificationRepository notificationRepository;
    private final MovieRepository movieRepository;
    private final ShowtimeRepository showtimeRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final SeatRepository seatRepository;

    // Cache tránh thông báo trùng lặp (lưu ID phim/suất chiếu đã thông báo)
    private final Set<String> notifiedCache = ConcurrentHashMap.newKeySet();

    /**
     * 🎬 PHIM MỚI RA MẮT - Chạy mỗi 5 phút
     * 
     * Kiểm tra phim nào đang chiếu (NOW_SHOWING) mà chưa thông báo
     * → Gửi thông báo cho TẤT CẢ users
     */
    @Scheduled(fixedDelay = 1800000, initialDelay = 60000) // 30 phút, chờ 1 phút sau khi khởi động
    public void notifyNewMovies() {
        List<Movie> nowShowing = movieRepository.findByStatus(MovieStatus.NOW_SHOWING);
        List<User> allUsers = userRepository.findAll();

        for (Movie movie : nowShowing) {
            String cacheKey = "MOVIE_NEW_" + movie.getId();
            
            // Chỉ thông báo trong vòng 3 ngày đầu ra mắt
            if (movie.getReleaseDate() != null 
                && movie.getReleaseDate().isAfter(LocalDate.now().minusDays(3))
                && !notifiedCache.contains(cacheKey)) {
                
                notifiedCache.add(cacheKey);
                
                for (User user : allUsers) {
                    Notification notif = Notification.builder()
                            .user(user)
                            .title("🎬 Phim mới: " + movie.getTitle())
                            .message("Phim " + movie.getTitle() + " đã chính thức ra rạp! Đặt vé ngay để có ghế đẹp nhất.")
                            .type("NEW_MOVIE")
                            .link("/movies/" + movie.getId())
                            .build();
                    notificationRepository.save(notif);
                }
                
                log.info("🎬 Đã gửi thông báo phim mới '{}' cho {} users", 
                        movie.getTitle(), allUsers.size());
            }
        }
    }

    /**
     * 🔥 VÉ SẮP HẾT - Chạy mỗi 2 phút
     * 
     * Kiểm tra suất chiếu nào còn dưới 10 ghế trống
     * → Gửi thông báo cho users đã từng xem phim đó hoặc tất cả users
     */
    @Scheduled(fixedDelay = 1800000, initialDelay = 120000) // 30 phút, chờ 2 phút
    public void notifyLowSeats() {
        // Lấy tất cả suất chiếu trong 24h tới
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime tomorrow = now.plusHours(24);
        
        List<Showtime> upcomingShowtimes = showtimeRepository.findAll().stream()
                .filter(s -> s.getStartTime().isAfter(now) && s.getStartTime().isBefore(tomorrow))
                .filter(Showtime::getIsActive)
                .toList();

        for (Showtime showtime : upcomingShowtimes) {
            String cacheKey = "LOW_SEATS_" + showtime.getId();
            
            if (notifiedCache.contains(cacheKey)) continue;

            // Đếm ghế đã đặt
            long bookedSeats = bookingRepository.countBookedSeats(showtime.getId());
            // Tổng ghế trong phòng
            long totalSeats = seatRepository.countByScreenId(showtime.getScreen().getId());
            long availableSeats = totalSeats - bookedSeats;

            // Nếu còn dưới 10 ghế → thông báo
            if (availableSeats > 0 && availableSeats <= 10) {
                notifiedCache.add(cacheKey);
                
                List<User> allUsers = userRepository.findAll();
                String movieTitle = showtime.getMovie().getTitle();
                String time = showtime.getStartTime().toLocalTime().toString();
                
                for (User user : allUsers) {
                    Notification notif = Notification.builder()
                            .user(user)
                            .title("🔥 Sắp hết vé: " + movieTitle)
                            .message("Suất " + time + " chỉ còn " + availableSeats + " ghế trống! Đặt ngay kẻo hết.")
                            .type("LOW_SEATS")
                            .link("/movies/" + showtime.getMovie().getId())
                            .build();
                    notificationRepository.save(notif);
                }
                
                log.info("🔥 Thông báo sắp hết vé: {} suất {} - còn {} ghế", 
                        movieTitle, time, availableSeats);
            }
        }
    }

    /**
     * ⏰ NHẮC LỊCH CHIẾU - Chạy mỗi 5 phút
     * 
     * Nhắc user đã đặt vé: "Phim X bắt đầu sau 2 tiếng!"
     */
    @Scheduled(fixedDelay = 1800000, initialDelay = 180000) // 30 phút, chờ 3 phút
    public void remindUpcomingShowtimes() {
        LocalDateTime reminderStart = LocalDateTime.now().plusHours(1).plusMinutes(55);
        LocalDateTime reminderEnd = LocalDateTime.now().plusHours(2).plusMinutes(5);

        bookingRepository.findAll().stream()
                .filter(b -> b.getShowtime().getStartTime().isAfter(reminderStart)
                        && b.getShowtime().getStartTime().isBefore(reminderEnd)
                        && b.getStatus().name().equals("CONFIRMED"))
                .forEach(booking -> {
                    String cacheKey = "REMIND_" + booking.getId();
                    if (notifiedCache.contains(cacheKey)) return;
                    notifiedCache.add(cacheKey);

                    String time = booking.getShowtime().getStartTime().toLocalTime().toString();
                    Notification notif = Notification.builder()
                            .user(booking.getUser())
                            .title("⏰ Sắp đến giờ chiếu!")
                            .message(booking.getShowtime().getMovie().getTitle() 
                                    + " bắt đầu lúc " + time 
                                    + " tại " + booking.getShowtime().getScreen().getCinema().getName()
                                    + ". Đừng quên nhé!")
                            .type("REMINDER")
                            .link("/bookings/history")
                            .build();
                    notificationRepository.save(notif);
                    
                    log.info("⏰ Nhắc lịch: {} - {} lúc {}", 
                            booking.getUser().getUsername(),
                            booking.getShowtime().getMovie().getTitle(), time);
                });
    }

    /**
     * 🎉 PHIM SẮP CHIẾU - Chạy mỗi giờ
     * 
     * Thông báo phim COMING_SOON sắp ra mắt trong 3 ngày tới
     */
    @Scheduled(fixedDelay = 3600000, initialDelay = 240000) // 1 giờ, chờ 4 phút
    public void notifyComingSoon() {
        List<Movie> comingSoon = movieRepository.findByStatus(MovieStatus.COMING_SOON);
        
        for (Movie movie : comingSoon) {
            if (movie.getReleaseDate() == null) continue;
            
            long daysUntilRelease = java.time.temporal.ChronoUnit.DAYS.between(
                    LocalDate.now(), movie.getReleaseDate());
            
            // Thông báo khi còn đúng 3 ngày hoặc 1 ngày
            if (daysUntilRelease == 3 || daysUntilRelease == 1) {
                String cacheKey = "COMING_" + movie.getId() + "_" + daysUntilRelease;
                if (notifiedCache.contains(cacheKey)) return;
                notifiedCache.add(cacheKey);
                
                List<User> allUsers = userRepository.findAll();
                for (User user : allUsers) {
                    Notification notif = Notification.builder()
                            .user(user)
                            .title("🎉 " + movie.getTitle() + " sắp ra mắt!")
                            .message("Chỉ còn " + daysUntilRelease + " ngày nữa! Đặt vé trước để có ghế tốt nhất.")
                            .type("COMING_SOON")
                            .link("/movies/" + movie.getId())
                            .build();
                    notificationRepository.save(notif);
                }
                
                log.info("🎉 Thông báo phim sắp chiếu: {} - còn {} ngày", 
                        movie.getTitle(), daysUntilRelease);
            }
        }
    }
}
