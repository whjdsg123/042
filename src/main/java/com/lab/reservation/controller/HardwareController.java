package com.lab.reservation.controller;

import com.lab.reservation.dto.ApiResponse;
import com.lab.reservation.dto.HardwareDeviceDTO;
import com.lab.reservation.entity.HardwareDevice;
import com.lab.reservation.entity.Reservation;
import com.lab.reservation.repository.ReservationRepository;
import com.lab.reservation.service.HardwareDeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/hardware")
public class HardwareController {

    @Autowired
    private HardwareDeviceService hardwareDeviceService;

    @Autowired
    private ReservationRepository reservationRepository;

    @PostMapping("/auth")
    public ResponseEntity<ApiResponse<Map<String, Object>>> authenticateDevice(
            @RequestHeader(value = "X-Device-API-Key", required = false) String apiKey,
            @RequestBody(required = false) AuthRequest request) {

        String actualApiKey = apiKey;
        if (actualApiKey == null && request != null) {
            actualApiKey = request.getApiKey();
        }

        if (actualApiKey == null || actualApiKey.isEmpty()) {
            return ResponseEntity.ok(ApiResponse.unauthorized("缺少API密钥"));
        }

        Optional<HardwareDevice> device = hardwareDeviceService.authenticateDevice(actualApiKey);
        if (!device.isPresent()) {
            return ResponseEntity.ok(ApiResponse.unauthorized("设备认证失败"));
        }

        HardwareDevice d = device.get();
        Map<String, Object> result = new HashMap<>();
        result.put("deviceId", d.getDeviceId());
        result.put("deviceName", d.getDeviceName());
        result.put("location", d.getLocation());
        result.put("authenticated", true);
        result.put("serverTime", LocalDateTime.now().toString());

        return ResponseEntity.ok(ApiResponse.success("认证成功", result));
    }

    @PostMapping("/scan")
    public ResponseEntity<ApiResponse<Map<String, Object>>> scanQRCode(
            @RequestHeader(value = "X-Device-API-Key", required = false) String apiKey,
            @RequestBody ScanRequest request) {

        Optional<HardwareDevice> device = hardwareDeviceService.authenticateDevice(apiKey);
        if (!device.isPresent()) {
            return ResponseEntity.ok(ApiResponse.unauthorized("设备认证失败"));
        }

        if (request == null || request.getQrContent() == null || request.getQrContent().isEmpty()) {
            return ResponseEntity.ok(ApiResponse.badRequest("缺少二维码内容"));
        }

        Map<String, Object> parsedData = parseQRCodeContent(request.getQrContent());
        if (parsedData == null) {
            return ResponseEntity.ok(ApiResponse.badRequest("无效的二维码格式"));
        }

        Long reservationId = (Long) parsedData.get("reservationId");
        String checkInCode = (String) parsedData.get("checkInCode");

        if (reservationId == null || checkInCode == null) {
            return ResponseEntity.ok(ApiResponse.badRequest("二维码数据不完整"));
        }

        Optional<Reservation> reservationOpt = reservationRepository.findById(reservationId);
        if (!reservationOpt.isPresent()) {
            return ResponseEntity.ok(ApiResponse.notFound("预约不存在"));
        }

        Reservation reservation = reservationOpt.get();

        Map<String, Object> result = new HashMap<>();
        result.put("reservationId", reservation.getId());
        result.put("checkInCode", checkInCode);
        result.put("studentName", reservation.getStudent().getName());
        result.put("instrumentName", reservation.getInstrument().getName());
        result.put("instrumentModel", reservation.getInstrument().getModel());
        result.put("startTime", reservation.getStartTime().toString());
        result.put("endTime", reservation.getEndTime().toString());
        result.put("status", reservation.getStatus().name());
        result.put("canCheckIn", reservation.getStatus() == Reservation.ReservationStatus.APPROVED);
        result.put("deviceLocation", device.get().getLocation());
        result.put("scanTime", LocalDateTime.now().toString());

        return ResponseEntity.ok(ApiResponse.success("二维码解析成功", result));
    }

    @PostMapping("/checkin")
    public ResponseEntity<ApiResponse<Map<String, Object>>> checkIn(
            @RequestHeader(value = "X-Device-API-Key", required = false) String apiKey,
            @RequestBody CheckInRequest request) {

        Optional<HardwareDevice> device = hardwareDeviceService.authenticateDevice(apiKey);
        if (!device.isPresent()) {
            return ResponseEntity.ok(ApiResponse.unauthorized("设备认证失败"));
        }

        if (request == null || request.getReservationId() == null) {
            return ResponseEntity.ok(ApiResponse.badRequest("缺少必要参数"));
        }

        Optional<Reservation> reservationOpt = reservationRepository.findById(request.getReservationId());
        if (!reservationOpt.isPresent()) {
            return ResponseEntity.ok(ApiResponse.notFound("预约不存在"));
        }

        Reservation reservation = reservationOpt.get();

        if (reservation.getStatus() != Reservation.ReservationStatus.APPROVED) {
            return ResponseEntity.ok(ApiResponse.badRequest("预约状态不允许签到"));
        }

        if (request.getCheckInCode() != null && !request.getCheckInCode().isEmpty()) {
            if (!request.getCheckInCode().equals(reservation.getCheckInCode())) {
                return ResponseEntity.ok(ApiResponse.badRequest("签到码不正确"));
            }
        }

        reservation.setStatus(Reservation.ReservationStatus.CHECKED_IN);
        reservation.setCheckedInAt(LocalDateTime.now());
        reservation = reservationRepository.save(reservation);

        Map<String, Object> result = new HashMap<>();
        result.put("reservationId", reservation.getId());
        result.put("status", reservation.getStatus().name());
        result.put("checkedInAt", reservation.getCheckedInAt().toString());
        result.put("studentName", reservation.getStudent().getName());
        result.put("instrumentName", reservation.getInstrument().getName());
        result.put("deviceId", device.get().getDeviceId());
        result.put("deviceLocation", device.get().getLocation());

        return ResponseEntity.ok(ApiResponse.success("签到成功", result));
    }

    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<Map<String, Object>>> checkOut(
            @RequestHeader(value = "X-Device-API-Key", required = false) String apiKey,
            @RequestBody CheckOutRequest request) {

        Optional<HardwareDevice> device = hardwareDeviceService.authenticateDevice(apiKey);
        if (!device.isPresent()) {
            return ResponseEntity.ok(ApiResponse.unauthorized("设备认证失败"));
        }

        if (request == null || request.getReservationId() == null) {
            return ResponseEntity.ok(ApiResponse.badRequest("缺少必要参数"));
        }

        Optional<Reservation> reservationOpt = reservationRepository.findById(request.getReservationId());
        if (!reservationOpt.isPresent()) {
            return ResponseEntity.ok(ApiResponse.notFound("预约不存在"));
        }

        Reservation reservation = reservationOpt.get();

        if (reservation.getStatus() != Reservation.ReservationStatus.CHECKED_IN) {
            return ResponseEntity.ok(ApiResponse.badRequest("预约状态不允许签退"));
        }

        reservation.setStatus(Reservation.ReservationStatus.COMPLETED);
        reservation.setCheckedOutAt(LocalDateTime.now());
        reservation = reservationRepository.save(reservation);

        Map<String, Object> result = new HashMap<>();
        result.put("reservationId", reservation.getId());
        result.put("status", reservation.getStatus().name());
        result.put("checkedOutAt", reservation.getCheckedOutAt().toString());
        result.put("studentName", reservation.getStudent().getName());
        result.put("instrumentName", reservation.getInstrument().getName());
        result.put("deviceId", device.get().getDeviceId());

        return ResponseEntity.ok(ApiResponse.success("签退成功", result));
    }

    @PostMapping("/heartbeat")
    public ResponseEntity<ApiResponse<Map<String, Object>>> heartbeat(
            @RequestHeader(value = "X-Device-API-Key", required = false) String apiKey,
            @RequestBody(required = false) HeartbeatRequest request) {

        Optional<HardwareDevice> device = hardwareDeviceService.authenticateDevice(apiKey);
        if (!device.isPresent()) {
            return ResponseEntity.ok(ApiResponse.unauthorized("设备认证失败"));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("deviceId", device.get().getDeviceId());
        result.put("serverTime", LocalDateTime.now().toString());
        result.put("status", "online");

        return ResponseEntity.ok(ApiResponse.success("心跳正常", result));
    }

    @GetMapping("/devices")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<HardwareDeviceDTO>>> getAllDevices() {
        List<HardwareDeviceDTO> devices = hardwareDeviceService.getAllDevices();
        return ResponseEntity.ok(ApiResponse.success(devices));
    }

    @PostMapping("/devices")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<HardwareDeviceDTO>> createDevice(@RequestBody HardwareDeviceDTO dto) {
        try {
            HardwareDeviceDTO created = hardwareDeviceService.createDevice(dto);
            return ResponseEntity.ok(ApiResponse.success("设备创建成功", created));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/devices/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<HardwareDeviceDTO>> updateDevice(
            @PathVariable Long id,
            @RequestBody HardwareDeviceDTO dto) {
        try {
            HardwareDeviceDTO updated = hardwareDeviceService.updateDevice(id, dto);
            return ResponseEntity.ok(ApiResponse.success("设备更新成功", updated));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/devices/{id}/regenerate-key")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<HardwareDeviceDTO>> regenerateApiKey(@PathVariable Long id) {
        try {
            HardwareDeviceDTO device = hardwareDeviceService.regenerateApiKey(id);
            return ResponseEntity.ok(ApiResponse.success("API密钥已重新生成", device));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/devices/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteDevice(@PathVariable Long id) {
        try {
            hardwareDeviceService.deleteDevice(id);
            return ResponseEntity.ok(ApiResponse.success("设备已删除", null));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    private Map<String, Object> parseQRCodeContent(String content) {
        try {
            Map<String, Object> result = new HashMap<>();

            if (content.startsWith("RESERVATION:")) {
                String[] parts = content.substring(12).split(";");
                for (String part : parts) {
                    String[] keyValue = part.split(":", 2);
                    if (keyValue.length == 2) {
                        String key = keyValue[0];
                        String value = keyValue[1];

                        if ("RESERVATION".equalsIgnoreCase(key) || "ID".equalsIgnoreCase(key)) {
                            try {
                                result.put("reservationId", Long.parseLong(value));
                            } catch (NumberFormatException e) {
                            }
                        } else if ("CODE".equalsIgnoreCase(key)) {
                            result.put("checkInCode", value);
                        } else if ("TIMESTAMP".equalsIgnoreCase(key)) {
                            result.put("timestamp", value);
                        }
                    }
                }
            }

            return result;
        } catch (Exception e) {
            return null;
        }
    }

    public static class AuthRequest {
        private String apiKey;

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    }

    public static class ScanRequest {
        private String qrContent;

        public String getQrContent() { return qrContent; }
        public void setQrContent(String qrContent) { this.qrContent = qrContent; }
    }

    public static class CheckInRequest {
        private Long reservationId;
        private String checkInCode;

        public Long getReservationId() { return reservationId; }
        public void setReservationId(Long reservationId) { this.reservationId = reservationId; }
        public String getCheckInCode() { return checkInCode; }
        public void setCheckInCode(String checkInCode) { this.checkInCode = checkInCode; }
    }

    public static class CheckOutRequest {
        private Long reservationId;

        public Long getReservationId() { return reservationId; }
        public void setReservationId(Long reservationId) { this.reservationId = reservationId; }
    }

    public static class HeartbeatRequest {
        private String deviceStatus;

        public String getDeviceStatus() { return deviceStatus; }
        public void setDeviceStatus(String deviceStatus) { this.deviceStatus = deviceStatus; }
    }
}
