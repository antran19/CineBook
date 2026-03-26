package com.cinebook.model.entity;

import com.cinebook.model.enums.SeatType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "seats")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "screen_id", nullable = false)
    private Screen screen;

    @Column(name = "row_name", nullable = false, length = 5)
    private String rowName; // VD: "A", "B", "C"

    @Column(name = "seat_number", nullable = false)
    private Integer seatNumber; // VD: 1, 2, 3

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private SeatType type = SeatType.STANDARD;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    /**
     * Trả về tên hiển thị của ghế, VD: "A5", "B12"
     */
    public String getDisplayName() {
        return rowName + seatNumber;
    }
}
