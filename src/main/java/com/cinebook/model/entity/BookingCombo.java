package com.cinebook.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * BookingCombo — Liên kết Booking với Combo đã chọn.
 * 
 * Mỗi BookingCombo lưu:
 * - Combo nào, số lượng bao nhiêu, giá tổng
 * - Tùy chọn customize: vị bắp rang (popcornFlavor),
 *   cỡ nước (drinkSize) có phụ phí, loại nước (drinkType)
 * 
 * Phụ phí nâng cỡ nước:
 * - M: miễn phí | L: +5.000₫ | XL: +10.000₫
 */
@Entity
@Table(name = "booking_combos")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class BookingCombo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "combo_id", nullable = false)
    private Combo combo;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, precision = 10, scale = 0)
    private BigDecimal price; // Giá = combo.price * quantity

    @Column(name = "popcorn_flavor", columnDefinition = "NVARCHAR(30)")
    private String popcornFlavor; // Bơ, Phô Mai, Caramel

    @Column(name = "drink_size", length = 5)
    private String drinkSize; // M, L, XL (+5.000₫ nếu L, +10.000₫ nếu XL)

    @Column(name = "drink_type", columnDefinition = "NVARCHAR(30)")
    private String drinkType; // Coca-Cola, Pepsi, 7Up, Trà Đào, Nước Suối
}
