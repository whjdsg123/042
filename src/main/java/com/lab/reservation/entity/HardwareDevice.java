package com.lab.reservation.entity;

import lombok.Data;
import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "hardware_devices")
public class HardwareDevice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String deviceId;

    @Column(nullable = false)
    private String deviceName;

    private String deviceType;

    private String location;

    @Column(nullable = false)
    private String apiKey;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeviceStatus status;

    private LocalDateTime lastConnectedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public enum DeviceStatus {
        ACTIVE,
        INACTIVE,
        MAINTENANCE
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = DeviceStatus.ACTIVE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
