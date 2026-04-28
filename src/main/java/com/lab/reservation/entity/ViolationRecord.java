package com.lab.reservation.entity;

import lombok.Data;
import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "violation_records")
public class ViolationRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reservation_id")
    private Reservation reservation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ViolationType violationType;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ViolationStatus status;

    private LocalDateTime violationTime;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public enum ViolationType {
        NO_SHOW,
        LATE_CHECKIN,
        EARLY_CHECKOUT,
        OVERTIME,
        DAMAGE,
        OTHER
    }

    public enum ViolationStatus {
        PENDING,
        CONFIRMED,
        APPEALED,
        RESOLVED
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        violationTime = LocalDateTime.now();
        if (status == null) {
            status = ViolationStatus.PENDING;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
