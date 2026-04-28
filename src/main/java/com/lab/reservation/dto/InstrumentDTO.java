package com.lab.reservation.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class InstrumentDTO {
    private Long id;
    private String name;
    private String model;
    private String serialNumber;
    private String location;
    private String status;
    private String description;
    private String specifications;
    private String imageUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
