package com.lab.reservation.scheduler;

import com.lab.reservation.entity.Reservation;
import com.lab.reservation.entity.ViolationRecord;
import com.lab.reservation.repository.ReservationRepository;
import com.lab.reservation.repository.ViolationRecordRepository;
import com.lab.reservation.service.EmailService;
import com.lab.reservation.service.ReservationRuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class ReservationExpirationScheduler {

    private static final Logger logger = LoggerFactory.getLogger(ReservationExpirationScheduler.class);

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ViolationRecordRepository violationRecordRepository;

    @Autowired
    private ReservationRuleService reservationRuleService;

    @Autowired
    private EmailService emailService;

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void checkAndExpireReservations() {
        logger.info("开始检查超时未签到的预约...");

        var rule = reservationRuleService.getCurrentRule();
        int checkInBeforeMinutes = rule.getCheckInBeforeMinutes();

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expirationTime = now.minusMinutes(checkInBeforeMinutes);

        List<Reservation> expiredReservations = reservationRepository.findExpiredReservations(
                Reservation.ReservationStatus.APPROVED,
                expirationTime
        );

        for (Reservation reservation : expiredReservations) {
            if (reservation.getStartTime().plusMinutes(checkInBeforeMinutes).isBefore(now)) {
                try {
                    expireReservation(reservation);
                    logger.info("预约 {} 已因超时未签到而释放", reservation.getId());
                } catch (Exception e) {
                    logger.error("处理预约 {} 时发生错误: {}", reservation.getId(), e.getMessage());
                }
            }
        }

        logger.info("检查完成，共处理 {} 个超时预约", expiredReservations.size());
    }

    private void expireReservation(Reservation reservation) {
        reservation.setStatus(Reservation.ReservationStatus.EXPIRED);
        reservationRepository.save(reservation);

        ViolationRecord violation = new ViolationRecord();
        violation.setUser(reservation.getStudent());
        violation.setReservation(reservation);
        violation.setViolationType(ViolationRecord.ViolationType.NO_SHOW);
        violation.setDescription("预约未签到，预约时间: " + reservation.getStartTime() + " 至 " + reservation.getEndTime());
        violation.setStatus(ViolationRecord.ViolationStatus.PENDING);
        violationRecordRepository.save(violation);

        try {
            emailService.sendReservationCancelledEmail(reservation.getStudent(), reservation);
        } catch (Exception e) {
            logger.error("发送预约过期邮件时发生错误: {}", e.getMessage());
        }
    }

    @Scheduled(fixedRate = 300000)
    @Transactional
    public void sendCheckInReminders() {
        logger.info("开始发送签到提醒...");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime reminderTime = now.plusMinutes(30);

        List<Reservation> reservationsForReminder = reservationRepository.findReservationsForReminder(
                now,
                reminderTime
        );

        for (Reservation reservation : reservationsForReminder) {
            try {
                emailService.sendCheckInReminderEmail(reservation.getStudent(), reservation);
                reservation.setNotified(true);
                reservationRepository.save(reservation);
                logger.info("已向用户 {} 发送签到提醒", reservation.getStudent().getUsername());
            } catch (Exception e) {
                logger.error("发送签到提醒时发生错误: {}", e.getMessage());
            }
        }

        logger.info("签到提醒发送完成，共发送 {} 条", reservationsForReminder.size());
    }
}
