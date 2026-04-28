package com.lab.reservation.service;

import com.lab.reservation.dto.ReservationDTO;
import com.lab.reservation.dto.ReservationRequest;
import com.lab.reservation.entity.Instrument;
import com.lab.reservation.entity.Reservation;
import com.lab.reservation.entity.User;
import com.lab.reservation.repository.InstrumentRepository;
import com.lab.reservation.repository.ReservationRepository;
import com.lab.reservation.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InstrumentRepository instrumentRepository;

    @Autowired
    private ReservationRuleService reservationRuleService;

    public List<ReservationDTO> getAllReservations() {
        return reservationRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public ReservationDTO getReservationById(Long id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("预约不存在"));
        return convertToDTO(reservation);
    }

    public List<ReservationDTO> getReservationsByStudent(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        return reservationRepository.findByStudentId(user.getId()).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public List<ReservationDTO> getReservationsByInstrumentId(Long instrumentId) {
        return reservationRepository.findByInstrumentId(instrumentId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public List<ReservationDTO> searchReservations(String instrumentName, String instrumentModel, String location, String status) {
        Reservation.ReservationStatus statusEnum = null;
        if (status != null && !status.isEmpty()) {
            try {
                statusEnum = Reservation.ReservationStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("无效的状态值");
            }
        }

        List<Reservation> reservations = reservationRepository.searchReservations(instrumentName, instrumentModel, location, statusEnum);
        return reservations.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public List<ReservationDTO> getPendingReservations() {
        return reservationRepository.findByStatus(Reservation.ReservationStatus.PENDING).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public ReservationDTO createReservation(String username, ReservationRequest request) {
        User student = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        Instrument instrument = instrumentRepository.findById(request.getInstrumentId())
                .orElseThrow(() -> new RuntimeException("仪器不存在"));

        if (instrument.getStatus() != Instrument.InstrumentStatus.AVAILABLE) {
            throw new RuntimeException("该仪器当前不可用");
        }

        validateReservationTime(request.getStartTime(), request.getEndTime());

        checkTimeConflict(instrument.getId(), request.getStartTime(), request.getEndTime());

        long activeReservations = reservationRepository.countByStudentIdAndStatusIn(
                student.getId(),
                Arrays.asList(Reservation.ReservationStatus.PENDING, Reservation.ReservationStatus.APPROVED)
        );

        if (activeReservations >= reservationRuleService.getCurrentRule().getMaxReservationsPerUser()) {
            throw new RuntimeException("您的活跃预约数已达上限");
        }

        Reservation reservation = new Reservation();
        reservation.setStudent(student);
        reservation.setInstrument(instrument);
        reservation.setStartTime(request.getStartTime());
        reservation.setEndTime(request.getEndTime());
        reservation.setPurpose(request.getPurpose());
        reservation.setStatus(Reservation.ReservationStatus.PENDING);

        reservation = reservationRepository.save(reservation);
        return convertToDTO(reservation);
    }

    @Transactional
    public ReservationDTO approveReservation(Long id, String teacherUsername, String comments) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("预约不存在"));

        if (reservation.getStatus() != Reservation.ReservationStatus.PENDING) {
            throw new RuntimeException("只有待审批的预约可以审批");
        }

        User teacher = userRepository.findByUsername(teacherUsername)
                .orElseThrow(() -> new RuntimeException("审批用户不存在"));

        reservation.setApprovedBy(teacher);
        reservation.setStatus(Reservation.ReservationStatus.APPROVED);
        reservation.setApprovalComments(comments);
        reservation.setCheckInCode(generateCheckInCode());

        reservation = reservationRepository.save(reservation);
        return convertToDTO(reservation);
    }

    @Transactional
    public ReservationDTO rejectReservation(Long id, String teacherUsername, String comments) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("预约不存在"));

        if (reservation.getStatus() != Reservation.ReservationStatus.PENDING) {
            throw new RuntimeException("只有待审批的预约可以审批");
        }

        User teacher = userRepository.findByUsername(teacherUsername)
                .orElseThrow(() -> new RuntimeException("审批用户不存在"));

        reservation.setApprovedBy(teacher);
        reservation.setStatus(Reservation.ReservationStatus.REJECTED);
        reservation.setApprovalComments(comments);

        reservation = reservationRepository.save(reservation);
        return convertToDTO(reservation);
    }

    @Transactional
    public ReservationDTO cancelReservation(Long id, String username) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("预约不存在"));

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        if (!reservation.getStudent().getId().equals(user.getId()) &&
            user.getRole() != User.Role.ADMIN) {
            throw new RuntimeException("您没有权限取消此预约");
        }

        if (reservation.getStatus() != Reservation.ReservationStatus.PENDING &&
            reservation.getStatus() != Reservation.ReservationStatus.APPROVED) {
            throw new RuntimeException("该预约状态无法取消");
        }

        LocalDateTime now = LocalDateTime.now();
        long hoursUntilStart = Duration.between(now, reservation.getStartTime()).toHours();

        if (hoursUntilStart < reservationRuleService.getCurrentRule().getCancelBeforeHours()) {
            throw new RuntimeException("距离预约开始时间不足" + reservationRuleService.getCurrentRule().getCancelBeforeHours() + "小时，无法取消");
        }

        reservation.setStatus(Reservation.ReservationStatus.CANCELLED);
        reservation = reservationRepository.save(reservation);
        return convertToDTO(reservation);
    }

    public List<ReservationDTO> getReservationsByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return reservationRepository.findByDateRange(startDate, endDate).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    private void validateReservationTime(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime.isBefore(LocalDateTime.now())) {
            throw new RuntimeException("预约开始时间不能早于当前时间");
        }

        if (endTime.isBefore(startTime)) {
            throw new RuntimeException("结束时间不能早于开始时间");
        }

        long durationMinutes = Duration.between(startTime, endTime).toMinutes();
        var rule = reservationRuleService.getCurrentRule();

        if (durationMinutes < rule.getMinDurationMinutes()) {
            throw new RuntimeException("预约时长不能少于" + rule.getMinDurationMinutes() + "分钟");
        }

        if (durationMinutes > rule.getMaxDurationMinutes()) {
            throw new RuntimeException("预约时长不能超过" + rule.getMaxDurationMinutes() + "分钟");
        }

        if (startTime.toLocalTime().isBefore(rule.getWorkStartTime()) ||
            endTime.toLocalTime().isAfter(rule.getWorkEndTime())) {
            throw new RuntimeException("预约时间必须在工作时间内(" + rule.getWorkStartTime() + " - " + rule.getWorkEndTime() + ")");
        }

        int dayOfWeek = startTime.getDayOfWeek().getValue();
        if (!rule.getAllowWeekend() && (dayOfWeek == 6 || dayOfWeek == 7)) {
            throw new RuntimeException("周末不允许预约");
        }
    }

    private void checkTimeConflict(Long instrumentId, LocalDateTime startTime, LocalDateTime endTime) {
        List<Reservation> conflicting = reservationRepository.findConflictingReservations(
                instrumentId,
                startTime,
                endTime,
                Arrays.asList(Reservation.ReservationStatus.PENDING, Reservation.ReservationStatus.APPROVED, Reservation.ReservationStatus.CHECKED_IN)
        );

        if (!conflicting.isEmpty()) {
            throw new RuntimeException("该时间段仪器已被占用");
        }
    }

    private String generateCheckInCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private ReservationDTO convertToDTO(Reservation reservation) {
        ReservationDTO dto = new ReservationDTO();
        dto.setId(reservation.getId());
        dto.setStudentId(reservation.getStudent().getId());
        dto.setStudentName(reservation.getStudent().getName());
        dto.setStudentUsername(reservation.getStudent().getUsername());
        dto.setInstrumentId(reservation.getInstrument().getId());
        dto.setInstrumentName(reservation.getInstrument().getName());
        dto.setInstrumentModel(reservation.getInstrument().getModel());
        dto.setInstrumentLocation(reservation.getInstrument().getLocation());

        if (reservation.getApprovedBy() != null) {
            dto.setApprovedById(reservation.getApprovedBy().getId());
            dto.setApprovedByName(reservation.getApprovedBy().getName());
        }

        dto.setStartTime(reservation.getStartTime());
        dto.setEndTime(reservation.getEndTime());
        dto.setStatus(reservation.getStatus().name());
        dto.setPurpose(reservation.getPurpose());
        dto.setApprovalComments(reservation.getApprovalComments());
        dto.setCheckInCode(reservation.getCheckInCode());
        dto.setCheckedInAt(reservation.getCheckedInAt());
        dto.setCheckedOutAt(reservation.getCheckedOutAt());
        dto.setCreatedAt(reservation.getCreatedAt());
        dto.setUpdatedAt(reservation.getUpdatedAt());

        return dto;
    }
}
