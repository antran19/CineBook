package com.cinebook.model.entity;

import com.cinebook.model.enums.MembershipTier;
import com.cinebook.model.enums.Role;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entity User - Bảng người dùng trong hệ thống
 * 
 * Mỗi user có thể đặt nhiều vé (bookings) và viết nhiều đánh giá (reviews).
 * Có hệ thống điểm thành viên (Loyalty): tích điểm → lên hạng → giảm giá.
 */
@Entity
@Table(name = "users")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(name = "full_name", nullable = false, columnDefinition = "NVARCHAR(100)")
    private String fullName;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(length = 15)
    private String phone;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(length = 255)
    private String avatar;

    // Phân quyền: USER / STAFF / MANAGER / ADMIN
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private Role role = Role.USER;

    // Rạp mà MANAGER quản lý
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "managed_cinema_id")
    private Cinema managedCinema;

    // ===== HỆ THỐNG THÀNH VIÊN (Loyalty) =====

    // Điểm hiện có (có thể dùng để đổi quà / giảm giá)
    @Column(name = "loyalty_points")
    @Builder.Default
    private Integer loyaltyPoints = 0;

    // Tổng điểm tích lũy từ trước đến nay (dùng để xác định hạng, không giảm)
    @Column(name = "total_points")
    @Builder.Default
    private Integer totalPoints = 0;

    // Hạng thành viên: BRONZE, SILVER, GOLD, DIAMOND
    @Enumerated(EnumType.STRING)
    @Column(name = "membership_tier", length = 20)
    @Builder.Default
    private MembershipTier membershipTier = MembershipTier.BRONZE;

    // ===== TIMESTAMPS =====

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    // ===== QUAN HỆ =====

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Booking> bookings = new ArrayList<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Review> reviews = new ArrayList<>();

    // ===== HELPER METHODS =====

    /** Lấy hạng thành viên — trả về BRONZE nếu chưa set */
    public MembershipTier getMembershipTier() {
        return membershipTier != null ? membershipTier : MembershipTier.BRONZE;
    }

    /** Lấy điểm hiện có — trả về 0 nếu chưa set */
    public Integer getLoyaltyPoints() {
        return loyaltyPoints != null ? loyaltyPoints : 0;
    }

    /** Lấy tổng điểm — trả về 0 nếu chưa set */
    public Integer getTotalPoints() {
        return totalPoints != null ? totalPoints : 0;
    }

    /**
     * Tích điểm sau khi thanh toán thành công
     * Quy tắc: 1.000₫ = 1 điểm
     */
    public void addPoints(long amountSpent) {
        if (this.loyaltyPoints == null) this.loyaltyPoints = 0;
        if (this.totalPoints == null) this.totalPoints = 0;
        int pointsEarned = (int) (amountSpent / 1000);
        this.loyaltyPoints += pointsEarned;
        this.totalPoints += pointsEarned;
        // Tự động cập nhật hạng
        this.membershipTier = MembershipTier.fromPoints(this.totalPoints);
    }

    /**
     * Sử dụng điểm (VD: đổi giảm giá)
     * @return true nếu đủ điểm, false nếu không đủ
     */
    public boolean usePoints(int points) {
        if (this.loyaltyPoints >= points) {
            this.loyaltyPoints -= points;
            return true;
        }
        return false;
    }

    /** Số điểm cần thêm để lên hạng tiếp (null-safe) */
    public int pointsToNextTier() {
        MembershipTier tier = getMembershipTier(); // Dùng getter để tránh null
        int total = getTotalPoints();              // Dùng getter để tránh null
        return switch (tier) {
            case BRONZE -> MembershipTier.SILVER.getRequiredPoints() - total;
            case SILVER -> MembershipTier.GOLD.getRequiredPoints() - total;
            case GOLD -> MembershipTier.DIAMOND.getRequiredPoints() - total;
            case DIAMOND -> 0; // Đã max
        };
    }
}
