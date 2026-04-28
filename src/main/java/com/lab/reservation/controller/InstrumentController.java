package com.lab.reservation.controller;

import com.lab.reservation.dto.InstrumentDTO;
import com.lab.reservation.service.InstrumentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class InstrumentController {

    @Autowired
    private InstrumentService instrumentService;

    @GetMapping("/public/instruments")
    public ResponseEntity<List<InstrumentDTO>> getAllInstruments() {
        List<InstrumentDTO> instruments = instrumentService.getAllInstruments();
        return ResponseEntity.ok(instruments);
    }

    @GetMapping("/public/instruments/{id}")
    public ResponseEntity<?> getInstrumentById(@PathVariable Long id) {
        try {
            InstrumentDTO instrument = instrumentService.getInstrumentById(id);
            return ResponseEntity.ok(instrument);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/public/instruments/search")
    public ResponseEntity<?> searchInstruments(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String status) {
        try {
            List<InstrumentDTO> instruments = instrumentService.searchInstruments(name, model, location, status);
            return ResponseEntity.ok(instruments);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/public/instruments/available")
    public ResponseEntity<List<InstrumentDTO>> getAvailableInstruments() {
        List<InstrumentDTO> instruments = instrumentService.getAvailableInstruments();
        return ResponseEntity.ok(instruments);
    }

    @GetMapping("/public/instruments/locations")
    public ResponseEntity<List<String>> getAllLocations() {
        List<String> locations = instrumentService.getAllLocations();
        return ResponseEntity.ok(locations);
    }

    @GetMapping("/public/instruments/models")
    public ResponseEntity<List<String>> getAllModels() {
        List<String> models = instrumentService.getAllModels();
        return ResponseEntity.ok(models);
    }

    @PostMapping("/admin/instruments")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createInstrument(@RequestBody InstrumentDTO instrumentDTO) {
        try {
            InstrumentDTO created = instrumentService.createInstrument(instrumentDTO);
            return ResponseEntity.ok(created);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PutMapping("/admin/instruments/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateInstrument(@PathVariable Long id, @RequestBody InstrumentDTO instrumentDTO) {
        try {
            InstrumentDTO updated = instrumentService.updateInstrument(id, instrumentDTO);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/admin/instruments/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteInstrument(@PathVariable Long id) {
        try {
            instrumentService.deleteInstrument(id);
            return ResponseEntity.ok().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping("/admin/instruments/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestParam String status) {
        try {
            InstrumentDTO updated = instrumentService.updateStatus(id, status);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
