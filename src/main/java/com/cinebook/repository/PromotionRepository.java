package com.cinebook.repository;

import com.cinebook.model.entity.Promotion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository cho bảng Promotions - Truy vấn mã khuyến mãi
 */
@Repository
public interface PromotionRepository extends JpaRepository<Promotion, Long> {

    // Tìm mã khuyến mãi theo code (VD: "SALE20")
    Optional<Promotion> findByCode(String code);
}
