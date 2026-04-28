package com.lab.reservation.service;

import com.lab.reservation.dto.HardwareDeviceDTO;
import com.lab.reservation.entity.HardwareDevice;
import com.lab.reservation.repository.HardwareDeviceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class HardwareDeviceService {

    @Autowired
    private HardwareDeviceRepository hardwareDeviceRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public Optional<HardwareDevice> authenticateDevice(String apiKey) {
        Optional<HardwareDevice> device = hardwareDeviceRepository.findByApiKey(apiKey);
        if (device.isPresent() && device.get().getStatus() == HardwareDevice.DeviceStatus.ACTIVE) {
            HardwareDevice d = device.get();
            d.setLastConnectedAt(LocalDateTime.now());
            hardwareDeviceRepository.save(d);
            return Optional.of(d);
        }
        return Optional.empty();
    }

    public List<HardwareDeviceDTO> getAllDevices() {
        return hardwareDeviceRepository.findAll().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public HardwareDeviceDTO getDeviceById(Long id) {
        HardwareDevice device = hardwareDeviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("设备不存在"));
        return toDTO(device);
    }

    public HardwareDeviceDTO getDeviceByDeviceId(String deviceId) {
        HardwareDevice device = hardwareDeviceRepository.findByDeviceId(deviceId)
                .orElseThrow(() -> new RuntimeException("设备不存在"));
        return toDTO(device);
    }

    @Transactional
    public HardwareDeviceDTO createDevice(HardwareDeviceDTO dto) {
        if (hardwareDeviceRepository.existsByDeviceId(dto.getDeviceId())) {
            throw new RuntimeException("设备ID已存在");
        }

        HardwareDevice device = new HardwareDevice();
        device.setDeviceId(dto.getDeviceId());
        device.setDeviceName(dto.getDeviceName());
        device.setDeviceType(dto.getDeviceType() != null ? dto.getDeviceType() : "SCANNER");
        device.setLocation(dto.getLocation());
        device.setApiKey(generateApiKey());
        device.setDescription(dto.getDescription());
        device.setStatus(HardwareDevice.DeviceStatus.ACTIVE);

        device = hardwareDeviceRepository.save(device);
        return toDTO(device);
    }

    @Transactional
    public HardwareDeviceDTO updateDevice(Long id, HardwareDeviceDTO dto) {
        HardwareDevice device = hardwareDeviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("设备不存在"));

        if (dto.getDeviceName() != null) device.setDeviceName(dto.getDeviceName());
        if (dto.getDeviceType() != null) device.setDeviceType(dto.getDeviceType());
        if (dto.getLocation() != null) device.setLocation(dto.getLocation());
        if (dto.getDescription() != null) device.setDescription(dto.getDescription());
        if (dto.getStatus() != null) {
            try {
                device.setStatus(HardwareDevice.DeviceStatus.valueOf(dto.getStatus().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("无效的设备状态");
            }
        }

        device = hardwareDeviceRepository.save(device);
        return toDTO(device);
    }

    @Transactional
    public HardwareDeviceDTO regenerateApiKey(Long id) {
        HardwareDevice device = hardwareDeviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("设备不存在"));

        device.setApiKey(generateApiKey());
        device = hardwareDeviceRepository.save(device);
        return toDTO(device);
    }

    @Transactional
    public void deleteDevice(Long id) {
        HardwareDevice device = hardwareDeviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("设备不存在"));
        hardwareDeviceRepository.delete(device);
    }

    private String generateApiKey() {
        return "HW_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24).toUpperCase();
    }

    private HardwareDeviceDTO toDTO(HardwareDevice device) {
        HardwareDeviceDTO dto = new HardwareDeviceDTO();
        dto.setId(device.getId());
        dto.setDeviceId(device.getDeviceId());
        dto.setDeviceName(device.getDeviceName());
        dto.setDeviceType(device.getDeviceType());
        dto.setLocation(device.getLocation());
        dto.setApiKey(device.getApiKey());
        dto.setDescription(device.getDescription());
        dto.setStatus(device.getStatus().name());
        dto.setLastConnectedAt(device.getLastConnectedAt());
        dto.setCreatedAt(device.getCreatedAt());
        dto.setUpdatedAt(device.getUpdatedAt());
        return dto;
    }
}
