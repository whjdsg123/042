package com.lab.reservation.controller;

import com.lab.reservation.dto.ReservationRuleDTO;
import com.lab.reservation.service.ReservationRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReservationRuleController {

    @Autowired
    private ReservationRuleService reservationRuleService;

    @GetMapping("/public/rules/current")
    public ResponseEntity<ReservationRuleDTO> getCurrentRule() {
        ReservationRuleDTO rule = reservationRuleService.getCurrentRuleDTO();
        return ResponseEntity.ok(rule);
    }

    @GetMapping("/admin/rules")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ReservationRuleDTO>> getAllRules() {
        List<ReservationRuleDTO> rules = reservationRuleService.getAllRules();
        return ResponseEntity.ok(rules);
    }

    @GetMapping("/admin/rules/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getRuleById(@PathVariable Long id) {
        try {
            ReservationRuleDTO rule = reservationRuleService.getRuleById(id);
            return ResponseEntity.ok(rule);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/admin/rules")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createRule(@RequestBody ReservationRuleDTO ruleDTO) {
        try {
            ReservationRuleDTO created = reservationRuleService.createRule(ruleDTO);
            return ResponseEntity.ok(created);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PutMapping("/admin/rules/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateRule(@PathVariable Long id, @RequestBody ReservationRuleDTO ruleDTO) {
        try {
            ReservationRuleDTO updated = reservationRuleService.updateRule(id, ruleDTO);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/admin/rules/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteRule(@PathVariable Long id) {
        try {
            reservationRuleService.deleteRule(id);
            return ResponseEntity.ok().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
