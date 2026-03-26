package com.cinebook.repository;

import com.cinebook.model.entity.Combo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository cho bảng Combos - Truy vấn combo bắp nước
 */
@Repository
public interface ComboRepository extends JpaRepository<Combo, Long> {

    // Lấy danh sách combo đang bán
    List<Combo> findByIsActiveTrue();
}
