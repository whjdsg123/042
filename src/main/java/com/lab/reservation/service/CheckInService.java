package com.lab.reservation.service;

import com.lab.reservation.dto.ReservationDTO;
import com.lab.reservation.entity.Reservation;
import com.lab.reservation.entity.ViolationRecord;
import com.lab.reservation.repository.ReservationRepository;
import com.lab.reservation.repository.ViolationRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class CheckInService {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ViolationRecordRepository violationRecordRepository;

    @Autowired
    private ReservationRuleService reservationRuleService;

    @Autowired
    private QRCodeService qrCodeService;

    public String getCheckInQRCode(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new RuntimeException("预约不存在"));

        if (reservation.getStatus() != Reservation.ReservationStatus.APPROVED) {
            throw new RuntimeException("只有已批准的预约才能签到");
        }

        if (reservation.getCheckInCode() == null || reservation.getCheckInCode().isEmpty()) {
            throw new RuntimeException("签到码未生成，请联系管理员");
        }

        return qrCodeService.generateCheckInQRCode(reservationId, reservation.getCheckInCode());
    }

    @Transactional
    public ReservationDTO checkIn(Long reservationId, String checkInCode) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new RuntimeException("预约不存在"));

        if (reservation.getStatus() != Reservation.ReservationStatus.APPROVED) {
            throw new RuntimeException("只有已批准的预约才能签到");
        }

        if (!reservation.getCheckInCode().equals(checkInCode)) {
            throw new RuntimeException("签到码不正确");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime = reservation.getStartTime();

        var rule = reservationRuleService.getCurrentRule();
        long minutesUntilStart = Duration.between(now, startTime).toMinutes();

        if (minutesUntilStart < -rule.getCheckInBeforeMinutes()) {
            reservation.setStatus(Reservation.ReservationStatus.CHECKED_IN);
            reservation.setCheckedInAt(now);

            ViolationRecord violation = new ViolationRecord();
            violation.setUser(reservation.getStudent());
            violation.setReservation(reservation);
            violation.setViolationType(ViolationRecord.ViolationType.LATE_CHECKIN);
            violation.setDescription("迟到签到，比预约时间晚了 " + Math.abs(minutesUntilStart) + " 分钟");
            violation.setStatus(ViolationRecord.ViolationStatus.PENDING);
            violationRecordRepository.save(violation);
        } else if (now.isAfter(startTime)) {
            reservation.setStatus(Reservation.ReservationStatus.CHECKED_IN);
            reservation.setCheckedInAt(now);
        } else {
            throw new RuntimeException("签到时间过早，请在预约时间前 " + rule.getCheckInBeforeMinutes() + " 分钟内签到");
        }

        reservation = reservationRepository.save(reservation);
        return convertToDTO(reservation);
    }

    @Transactional
    public ReservationDTO checkOut(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new RuntimeException("预约不存在"));

        if (reservation.getStatus() != Reservation.ReservationStatus.CHECKED_IN) {
            throw new RuntimeException("只有已签到的预约才能签退");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime endTime = reservation.getEndTime();

        reservation.setStatus(Reservation.ReservationStatus.COMPLETED);
        reservation.setCheckedOutAt(now);

        if (now.isBefore(endTime)) {
            ViolationRecord violation = new ViolationRecord();
            violation.setUser(reservation.getStudent());
            violation.setReservation(reservation);
            violation.setViolationType(ViolationRecord.ViolationType.EARLY_CHECKOUT);
            violation.setDescription("提前签退，比预约结束时间早了 " + Duration.between(now, endTime).toMinutes() + " 分钟");
            violation.setStatus(ViolationRecord.ViolationStatus.PENDING);
            violationRecordRepository.save(violation);
        } else if (now.isAfter(endTime)) {
            ViolationRecord violation = new ViolationRecord();
            violation.setUser(reservation.getStudent());
            violation.setReservation(reservation);
            violation.setViolationType(ViolationRecord.ViolationType.OVERTIME);
            violation.setDescription("超时签退，比预约结束时间晚了 " + Duration.between(endTime, now).toMinutes() + " 分钟");
            violation.setStatus(ViolationRecord.ViolationStatus.PENDING);
            violationRecordRepository.save(violation);
        }

        reservation = reservationRepository.save(reservation);
        return convertToDTO(reservation);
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
