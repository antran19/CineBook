package com.cinebook.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * AuditLog - Ghi lại hành động quản trị (B5)
 */
@Entity
@Table(name = "audit_logs")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String action; // CREATE, UPDATE, DELETE, LOGIN, LOCK, UNLOCK

    @Column(nullable = false, columnDefinition = "NVARCHAR(100)")
    private String entity; // Movie, Cinema, User, Combo, Promotion...

    @Column(name = "entity_id")
    private Long entityId;

    @Column(columnDefinition = "NVARCHAR(MAX)")
    private String details; // Mô tả chi tiết

    @Column(nullable = false, length = 50)
    private String username; // Ai thực hiện

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
