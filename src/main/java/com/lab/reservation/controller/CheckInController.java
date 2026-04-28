package com.lab.reservation.controller;

import com.lab.reservation.service.CheckInService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class CheckInController {

    @Autowired
    private CheckInService checkInService;

    @GetMapping("/student/reservations/{id}/qrcode")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> getCheckInQRCode(@PathVariable Long id) {
        try {
            String qrCode = checkInService.getCheckInQRCode(id);
            return ResponseEntity.ok().body("{\"qrCode\": \"" + qrCode + "\"}");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/checkin")
    public ResponseEntity<?> checkIn(
            @RequestParam Long reservationId,
            @RequestParam String checkInCode) {
        try {
            var result = checkInService.checkIn(reservationId, checkInCode);
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/checkout")
    public ResponseEntity<?> checkOut(@RequestParam Long reservationId) {
        try {
            var result = checkInService.checkOut(reservationId);
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
