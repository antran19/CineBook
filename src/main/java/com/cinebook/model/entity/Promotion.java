package com.cinebook.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "promotions")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Promotion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code; // VD: "SALE20", "WELCOME50K"

    @Column(nullable = false, length = 100)
    private String name;

    @Column(columnDefinition = "NVARCHAR(MAX)")
    private String description;

    @Column(name = "discount_percent", precision = 5, scale = 2)
    private BigDecimal discountPercent; // VD: 10.00 = giảm 10%

    @Column(name = "max_discount", precision = 10, scale = 0)
    private BigDecimal maxDiscount; // Giảm tối đa (VND)

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "usage_limit")
    private Integer usageLimit; // Số lần dùng tối đa

    @Column(name = "used_count")
    @Builder.Default
    private Integer usedCount = 0;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    /**
     * Kiểm tra mã khuyến mãi còn hiệu lực không
     */
    public boolean isValid() {
        LocalDate now = LocalDate.now();
        return isActive
                && !now.isBefore(startDate)
                && !now.isAfter(endDate)
                && (usageLimit == null || usedCount < usageLimit);
    }
}
