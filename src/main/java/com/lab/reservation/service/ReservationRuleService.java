package com.lab.reservation.service;

import com.lab.reservation.dto.ReservationRuleDTO;
import com.lab.reservation.entity.ReservationRule;
import com.lab.reservation.repository.ReservationRuleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ReservationRuleService {

    @Autowired
    private ReservationRuleRepository reservationRuleRepository;

    private ReservationRule defaultRule;

    @PostConstruct
    public void init() {
        defaultRule = new ReservationRule();
        defaultRule.setMinDurationMinutes(30);
        defaultRule.setMaxDurationMinutes(240);
        defaultRule.setCancelBeforeHours(24);
        defaultRule.setCheckInBeforeMinutes(15);
        defaultRule.setWorkStartTime(LocalTime.of(8, 0));
        defaultRule.setWorkEndTime(LocalTime.of(18, 0));
        defaultRule.setAllowWeekend(false);
        defaultRule.setMaxReservationsPerUser(3);
    }

    public ReservationRule getCurrentRule() {
        Optional<ReservationRule> latestRule = reservationRuleRepository.findLatestRule();
        return latestRule.orElse(defaultRule);
    }

    public ReservationRuleDTO getCurrentRuleDTO() {
        return convertToDTO(getCurrentRule());
    }

    public List<ReservationRuleDTO> getAllRules() {
        return reservationRuleRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public ReservationRuleDTO getRuleById(Long id) {
        ReservationRule rule = reservationRuleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("规则不存在"));
        return convertToDTO(rule);
    }

    @Transactional
    public ReservationRuleDTO createRule(ReservationRuleDTO dto) {
        ReservationRule rule = new ReservationRule();
        rule.setMinDurationMinutes(dto.getMinDurationMinutes() != null ? dto.getMinDurationMinutes() : 30);
        rule.setMaxDurationMinutes(dto.getMaxDurationMinutes() != null ? dto.getMaxDurationMinutes() : 240);
        rule.setCancelBeforeHours(dto.getCancelBeforeHours() != null ? dto.getCancelBeforeHours() : 24);
        rule.setCheckInBeforeMinutes(dto.getCheckInBeforeMinutes() != null ? dto.getCheckInBeforeMinutes() : 15);
        rule.setWorkStartTime(dto.getWorkStartTime() != null ? dto.getWorkStartTime() : LocalTime.of(8, 0));
        rule.setWorkEndTime(dto.getWorkEndTime() != null ? dto.getWorkEndTime() : LocalTime.of(18, 0));
        rule.setAllowWeekend(dto.getAllowWeekend() != null ? dto.getAllowWeekend() : false);
        rule.setMaxReservationsPerUser(dto.getMaxReservationsPerUser() != null ? dto.getMaxReservationsPerUser() : 3);

        validateRule(rule);

        rule = reservationRuleRepository.save(rule);
        return convertToDTO(rule);
    }

    @Transactional
    public ReservationRuleDTO updateRule(Long id, ReservationRuleDTO dto) {
        ReservationRule rule = reservationRuleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("规则不存在"));

        if (dto.getMinDurationMinutes() != null) rule.setMinDurationMinutes(dto.getMinDurationMinutes());
        if (dto.getMaxDurationMinutes() != null) rule.setMaxDurationMinutes(dto.getMaxDurationMinutes());
        if (dto.getCancelBeforeHours() != null) rule.setCancelBeforeHours(dto.getCancelBeforeHours());
        if (dto.getCheckInBeforeMinutes() != null) rule.setCheckInBeforeMinutes(dto.getCheckInBeforeMinutes());
        if (dto.getWorkStartTime() != null) rule.setWorkStartTime(dto.getWorkStartTime());
        if (dto.getWorkEndTime() != null) rule.setWorkEndTime(dto.getWorkEndTime());
        if (dto.getAllowWeekend() != null) rule.setAllowWeekend(dto.getAllowWeekend());
        if (dto.getMaxReservationsPerUser() != null) rule.setMaxReservationsPerUser(dto.getMaxReservationsPerUser());

        validateRule(rule);

        rule = reservationRuleRepository.save(rule);
        return convertToDTO(rule);
    }

    @Transactional
    public void deleteRule(Long id) {
        ReservationRule rule = reservationRuleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("规则不存在"));
        reservationRuleRepository.delete(rule);
    }

    private void validateRule(ReservationRule rule) {
        if (rule.getMinDurationMinutes() <= 0) {
            throw new RuntimeException("最小预约时长必须大于0");
        }
        if (rule.getMaxDurationMinutes() <= rule.getMinDurationMinutes()) {
            throw new RuntimeException("最大预约时长必须大于最小预约时长");
        }
        if (rule.getCancelBeforeHours() <= 0) {
            throw new RuntimeException("提前取消时限必须大于0");
        }
        if (rule.getCheckInBeforeMinutes() <= 0) {
            throw new RuntimeException("签到时限必须大于0");
        }
        if (rule.getWorkStartTime().isAfter(rule.getWorkEndTime())) {
            throw new RuntimeException("工作开始时间不能晚于结束时间");
        }
        if (rule.getMaxReservationsPerUser() <= 0) {
            throw new RuntimeException("最大预约数必须大于0");
        }
    }

    private ReservationRuleDTO convertToDTO(ReservationRule rule) {
        ReservationRuleDTO dto = new ReservationRuleDTO();
        dto.setId(rule.getId());
        dto.setMinDurationMinutes(rule.getMinDurationMinutes());
        dto.setMaxDurationMinutes(rule.getMaxDurationMinutes());
        dto.setCancelBeforeHours(rule.getCancelBeforeHours());
        dto.setCheckInBeforeMinutes(rule.getCheckInBeforeMinutes());
        dto.setWorkStartTime(rule.getWorkStartTime());
        dto.setWorkEndTime(rule.getWorkEndTime());
        dto.setAllowWeekend(rule.getAllowWeekend());
        dto.setMaxReservationsPerUser(rule.getMaxReservationsPerUser());
        dto.setCreatedAt(rule.getCreatedAt());
        dto.setUpdatedAt(rule.getUpdatedAt());
        return dto;
    }
}
