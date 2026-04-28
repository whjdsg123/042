package com.lab.reservation.controller;

import com.lab.reservation.dto.*;
import com.lab.reservation.entity.*;
import com.lab.reservation.repository.*;
import com.lab.reservation.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/mobile")
public class MobileController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InstrumentRepository instrumentRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private InstrumentService instrumentService;

    @Autowired
    private CheckInService checkInService;

    @Autowired
    private ReportService reportService;

    @Autowired
    private QRCodeService qrCodeService;

    @Autowired
    private CalendarService calendarService;

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard(
            @AuthenticationPrincipal String username) {
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            return ResponseEntity.ok(ApiResponse.error("用户不存在"));
        }

        Map<String, Object> dashboard = new HashMap<>();

        List<Reservation> userReservations = reservationRepository.findByStudentId(user.getId());

        long pendingCount = userReservations.stream()
                .filter(r -> r.getStatus() == Reservation.ReservationStatus.PENDING)
                .count();
        long approvedCount = userReservations.stream()
                .filter(r -> r.getStatus() == Reservation.ReservationStatus.APPROVED)
                .count();
        long completedCount = userReservations.stream()
                .filter(r -> r.getStatus() == Reservation.ReservationStatus.COMPLETED)
                .count();

        dashboard.put("pendingReservations", pendingCount);
        dashboard.put("approvedReservations", approvedCount);
        dashboard.put("completedReservations", completedCount);

        List<Reservation> upcomingReservations = userReservations.stream()
                .filter(r -> r.getStatus() == Reservation.ReservationStatus.APPROVED)
                .filter(r -> r.getStartTime().isAfter(LocalDateTime.now()))
                .sorted(Comparator.comparing(Reservation::getStartTime))
                .limit(5)
                .collect(Collectors.toList());
        dashboard.put("upcomingReservations", upcomingReservations.stream()
                .map(this::toSimpleReservationDTO)
                .collect(Collectors.toList()));

        dashboard.put("user", toSimpleUserDTO(user));

        return ResponseEntity.ok(ApiResponse.success(dashboard));
    }

    @GetMapping("/instruments")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<InstrumentDTO>>> getInstruments(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            List<InstrumentDTO> instruments = instrumentService.searchInstruments(name, model, location, status);
            return ResponseEntity.ok(ApiResponse.success(instruments));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/instruments/{id}")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<InstrumentDTO>> getInstrument(@PathVariable Long id) {
        try {
            InstrumentDTO instrument = instrumentService.getInstrumentById(id);
            return ResponseEntity.ok(ApiResponse.success(instrument));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/instruments/{id}/slots")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<TimeSlotDTO>>> getAvailableSlots(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        try {
            List<TimeSlotDTO> slots = calendarService.getAvailableTimeSlots(id, date);
            return ResponseEntity.ok(ApiResponse.success(slots));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/reservations/my")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<ReservationDTO>>> getMyReservations(
            @AuthenticationPrincipal String username,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            List<ReservationDTO> reservations = reservationService.getReservationsByStudent(username);

            if (status != null && !status.isEmpty()) {
                reservations = reservations.stream()
                        .filter(r -> status.equalsIgnoreCase(r.getStatus()))
                        .collect(Collectors.toList());
            }

            return ResponseEntity.ok(ApiResponse.success(reservations));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/reservations/{id}")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ReservationDTO>> getReservation(@PathVariable Long id) {
        try {
            ReservationDTO reservation = reservationService.getReservationById(id);
            return ResponseEntity.ok(ApiResponse.success(reservation));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/reservations")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ReservationDTO>> createReservation(
            @AuthenticationPrincipal String username,
            @Valid @RequestBody ReservationRequest request) {
        try {
            ReservationDTO reservation = reservationService.createReservation(username, request);
            return ResponseEntity.ok(ApiResponse.success("预约申请已提交", reservation));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/reservations/{id}/cancel")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ReservationDTO>> cancelReservation(
            @AuthenticationPrincipal String username,
            @PathVariable Long id) {
        try {
            ReservationDTO reservation = reservationService.cancelReservation(id, username);
            return ResponseEntity.ok(ApiResponse.success("预约已取消", reservation));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/reservations/{id}/qrcode")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> getCheckInQRCode(@PathVariable Long id) {
        try {
            String qrCode = checkInService.getCheckInQRCode(id);
            return ResponseEntity.ok(ApiResponse.success(qrCode));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/checkin")
    public ResponseEntity<ApiResponse<ReservationDTO>> checkIn(
            @RequestParam Long reservationId,
            @RequestParam String checkInCode) {
        try {
            ReservationDTO result = checkInService.checkIn(reservationId, checkInCode);
            return ResponseEntity.ok(ApiResponse.success("签到成功", result));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<ReservationDTO>> checkOut(@RequestParam Long reservationId) {
        try {
            ReservationDTO result = checkInService.checkOut(reservationId);
            return ResponseEntity.ok(ApiResponse.success("签退成功", result));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/reports/my")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<ReportDTO>>> getMyReports(
            @AuthenticationPrincipal String username) {
        try {
            List<ReportDTO> reports = reportService.getReportsByStudent(username);
            return ResponseEntity.ok(ApiResponse.success(reports));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/profile")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserDTO>> getProfile(@AuthenticationPrincipal String username) {
        try {
            User user = userRepository.findByUsername(username).orElse(null);
            if (user == null) {
                return ResponseEntity.ok(ApiResponse.error("用户不存在"));
            }
            UserDTO dto = toUserDTO(user);
            return ResponseEntity.ok(ApiResponse.success(dto));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/profile")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserDTO>> updateProfile(
            @AuthenticationPrincipal String username,
            @RequestBody UpdateProfileRequest request) {
        try {
            User user = userRepository.findByUsername(username).orElse(null);
            if (user == null) {
                return ResponseEntity.ok(ApiResponse.error("用户不存在"));
            }

            if (request.getName() != null) user.setName(request.getName());
            if (request.getEmail() != null) user.setEmail(request.getEmail());
            if (request.getPhone() != null) user.setPhone(request.getPhone());

            user = userRepository.save(user);
            UserDTO dto = toUserDTO(user);
            return ResponseEntity.ok(ApiResponse.success("资料更新成功", dto));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    private SimpleReservationDTO toSimpleReservationDTO(Reservation reservation) {
        SimpleReservationDTO dto = new SimpleReservationDTO();
        dto.setId(reservation.getId());
        dto.setInstrumentName(reservation.getInstrument().getName());
        dto.setInstrumentModel(reservation.getInstrument().getModel());
        dto.setLocation(reservation.getInstrument().getLocation());
        dto.setStartTime(reservation.getStartTime());
        dto.setEndTime(reservation.getEndTime());
        dto.setStatus(reservation.getStatus().name());
        dto.setCheckInCode(reservation.getCheckInCode());
        return dto;
    }

    private SimpleUserDTO toSimpleUserDTO(User user) {
        SimpleUserDTO dto = new SimpleUserDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setName(user.getName());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole().name());
        return dto;
    }

    private UserDTO toUserDTO(User user) {
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setName(user.getName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setRole(user.getRole().name());
        dto.setCreatedAt(user.getCreatedAt());
        dto.setLastLoginAt(user.getLastLoginAt());
        dto.setEnabled(user.getEnabled());
        return dto;
    }

    public static class SimpleReservationDTO {
        private Long id;
        private String instrumentName;
        private String instrumentModel;
        private String location;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String status;
        private String checkInCode;

        // Getters and setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getInstrumentName() { return instrumentName; }
        public void setInstrumentName(String instrumentName) { this.instrumentName = instrumentName; }
        public String getInstrumentModel() { return instrumentModel; }
        public void setInstrumentModel(String instrumentModel) { this.instrumentModel = instrumentModel; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getCheckInCode() { return checkInCode; }
        public void setCheckInCode(String checkInCode) { this.checkInCode = checkInCode; }
    }

    public static class SimpleUserDTO {
        private Long id;
        private String username;
        private String name;
        private String email;
        private String role;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }

    public static class UpdateProfileRequest {
        private String name;
        private String email;
        private String phone;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
    }
}
