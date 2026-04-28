package com.lab.reservation.controller;

import com.lab.reservation.dto.ReservationDTO;
import com.lab.reservation.dto.ReservationRequest;
import com.lab.reservation.service.ReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    @GetMapping("/student/reservations/my")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<List<ReservationDTO>> getMyReservations(@AuthenticationPrincipal String username) {
        List<ReservationDTO> reservations = reservationService.getReservationsByStudent(username);
        return ResponseEntity.ok(reservations);
    }

    @GetMapping("/student/reservations/{id}")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> getReservationById(@PathVariable Long id) {
        try {
            ReservationDTO reservation = reservationService.getReservationById(id);
            return ResponseEntity.ok(reservation);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/student/reservations")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> createReservation(
            @AuthenticationPrincipal String username,
            @Valid @RequestBody ReservationRequest request) {
        try {
            ReservationDTO reservation = reservationService.createReservation(username, request);
            return ResponseEntity.ok(reservation);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/student/reservations/{id}/cancel")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> cancelReservation(
            @AuthenticationPrincipal String username,
            @PathVariable Long id) {
        try {
            ReservationDTO reservation = reservationService.cancelReservation(id, username);
            return ResponseEntity.ok(reservation);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/teacher/reservations/pending")
    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<List<ReservationDTO>> getPendingReservations() {
        List<ReservationDTO> reservations = reservationService.getPendingReservations();
        return ResponseEntity.ok(reservations);
    }

    @PostMapping("/teacher/reservations/{id}/approve")
    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> approveReservation(
            @AuthenticationPrincipal String username,
            @PathVariable Long id,
            @RequestBody(required = false) ApprovalRequest request) {
        try {
            String comments = (request != null) ? request.getComments() : null;
            ReservationDTO reservation = reservationService.approveReservation(id, username, comments);
            return ResponseEntity.ok(reservation);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/teacher/reservations/{id}/reject")
    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> rejectReservation(
            @AuthenticationPrincipal String username,
            @PathVariable Long id,
            @RequestBody(required = false) ApprovalRequest request) {
        try {
            String comments = (request != null) ? request.getComments() : null;
            ReservationDTO reservation = reservationService.rejectReservation(id, username, comments);
            return ResponseEntity.ok(reservation);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/admin/reservations")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ReservationDTO>> getAllReservations() {
        List<ReservationDTO> reservations = reservationService.getAllReservations();
        return ResponseEntity.ok(reservations);
    }

    @GetMapping("/admin/reservations/search")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> searchReservations(
            @RequestParam(required = false) String instrumentName,
            @RequestParam(required = false) String instrumentModel,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String status) {
        try {
            List<ReservationDTO> reservations = reservationService.searchReservations(instrumentName, instrumentModel, location, status);
            return ResponseEntity.ok(reservations);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/admin/reservations/instrument/{instrumentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ReservationDTO>> getReservationsByInstrumentId(@PathVariable Long instrumentId) {
        List<ReservationDTO> reservations = reservationService.getReservationsByInstrumentId(instrumentId);
        return ResponseEntity.ok(reservations);
    }

    @GetMapping("/admin/reservations/date-range")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ReservationDTO>> getReservationsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        List<ReservationDTO> reservations = reservationService.getReservationsByDateRange(startDate, endDate);
        return ResponseEntity.ok(reservations);
    }

    @GetMapping("/public/reservations/instrument/{instrumentId}")
    public ResponseEntity<List<ReservationDTO>> getPublicReservationsByInstrumentId(@PathVariable Long instrumentId) {
        List<ReservationDTO> reservations = reservationService.getReservationsByInstrumentId(instrumentId);
        return ResponseEntity.ok(reservations);
    }

    public static class ApprovalRequest {
        private String comments;

        public String getComments() {
            return comments;
        }

        public void setComments(String comments) {
            this.comments = comments;
        }
    }
}
