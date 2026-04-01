package com.cinebook.model.entity;

import com.cinebook.model.enums.ShowtimeFormat;
import com.cinebook.model.enums.ShowtimeLanguage;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "showtimes")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Showtime {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "movie_id", nullable = false)
    private Movie movie;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "screen_id", nullable = false)
    private Screen screen;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "base_price", nullable = false, precision = 10, scale = 0)
    private BigDecimal basePrice; // Giá vé cơ bản (VND)

    // === ĐỊNH DẠNG CHIẾU (mới) ===
    @Enumerated(EnumType.STRING)
    @Column(name = "format", length = 20)
    @Builder.Default
    private ShowtimeFormat format = ShowtimeFormat.TWO_D;

    // === NGÔN NGỮ / PHỤ ĐỀ (mới) ===
    @Enumerated(EnumType.STRING)
    @Column(name = "language", length = 20)
    @Builder.Default
    private ShowtimeLanguage language = ShowtimeLanguage.SUBTITLED;

    // === ĐẶT TRƯỚC (mới) ===
    @Column(name = "is_pre_sale")
    @Builder.Default
    private Boolean isPreSale = false; // Suất chiếu đặt trước (phim sắp chiếu)

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    // === Quan hệ ===
    @OneToMany(mappedBy = "showtime", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Booking> bookings = new ArrayList<>();

    /**
     * Helper: Lấy tên hiển thị đầy đủ (VD: "2D Phụ đề", "IMAX 3D Thuyết minh")
     */
    public String getFormatDisplay() {
        if (format == null) return "2D";
        return format.getDisplayName();
    }

    public String getLanguageDisplay() {
        if (language == null) return "Phụ đề Tiếng Việt";
        return language.getDisplayName();
    }

    public String getFullFormatDisplay() {
        return getFormatDisplay() + " " + getLanguageDisplay();
    }
}
