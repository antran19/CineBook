package com.cinebook.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "cinemas")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Cinema {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "NVARCHAR(100)")
    private String name;

    @Column(nullable = false, columnDefinition = "NVARCHAR(255)")
    private String address;

    @Column(nullable = false, columnDefinition = "NVARCHAR(50)")
    private String city;

    @Column(length = 15)
    private String phone;

    @Column(length = 500)
    private String image;

    // Tọa độ GPS cho Google Maps
    @Column
    private Double latitude;

    @Column
    private Double longitude;

    // Google Maps embed URL (fallback khi chưa có tọa độ)
    @Column(length = 500)
    private String mapUrl;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    // === Quan hệ ===
    @OneToMany(mappedBy = "cinema", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Screen> screens = new ArrayList<>();
}
