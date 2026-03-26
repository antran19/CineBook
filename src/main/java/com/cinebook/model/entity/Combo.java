package com.cinebook.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "combos")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Combo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "NVARCHAR(100)")
    private String name; // VD: "Combo Couple", "Bắp Lớn + 2 Nước"

    @Column(columnDefinition = "NVARCHAR(MAX)")
    private String description;

    @Column(length = 500)
    private String image;

    @Column(nullable = false, precision = 10, scale = 0)
    private BigDecimal price; // VND

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;
}
