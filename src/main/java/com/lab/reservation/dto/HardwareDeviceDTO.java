package com.lab.reservation.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class HardwareDeviceDTO {
    private Long id;
    private String deviceId;
    private String deviceName;
    private String deviceType;
    private String location;
    private String apiKey;
    private String description;
    private String status;
    private LocalDateTime lastConnectedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
