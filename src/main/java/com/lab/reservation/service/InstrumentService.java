package com.lab.reservation.service;

import com.lab.reservation.dto.InstrumentDTO;
import com.lab.reservation.entity.Instrument;
import com.lab.reservation.repository.InstrumentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class InstrumentService {

    @Autowired
    private InstrumentRepository instrumentRepository;

    public List<InstrumentDTO> getAllInstruments() {
        return instrumentRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public InstrumentDTO getInstrumentById(Long id) {
        Instrument instrument = instrumentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("仪器不存在"));
        return convertToDTO(instrument);
    }

    public List<InstrumentDTO> searchInstruments(String name, String model, String location, String status) {
        Instrument.InstrumentStatus statusEnum = null;
        if (status != null && !status.isEmpty()) {
            try {
                statusEnum = Instrument.InstrumentStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("无效的状态值");
            }
        }

        List<Instrument> instruments = instrumentRepository.searchInstruments(name, model, location, statusEnum);
        return instruments.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public List<InstrumentDTO> getAvailableInstruments() {
        return instrumentRepository.findByStatus(Instrument.InstrumentStatus.AVAILABLE).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public InstrumentDTO createInstrument(InstrumentDTO dto) {
        Instrument instrument = new Instrument();
        instrument.setName(dto.getName());
        instrument.setModel(dto.getModel());
        instrument.setSerialNumber(dto.getSerialNumber());
        instrument.setLocation(dto.getLocation());
        instrument.setDescription(dto.getDescription());
        instrument.setSpecifications(dto.getSpecifications());
        instrument.setImageUrl(dto.getImageUrl());
        instrument.setStatus(Instrument.InstrumentStatus.AVAILABLE);

        instrument = instrumentRepository.save(instrument);
        return convertToDTO(instrument);
    }

    @Transactional
    public InstrumentDTO updateInstrument(Long id, InstrumentDTO dto) {
        Instrument instrument = instrumentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("仪器不存在"));

        if (dto.getName() != null) instrument.setName(dto.getName());
        if (dto.getModel() != null) instrument.setModel(dto.getModel());
        if (dto.getSerialNumber() != null) instrument.setSerialNumber(dto.getSerialNumber());
        if (dto.getLocation() != null) instrument.setLocation(dto.getLocation());
        if (dto.getDescription() != null) instrument.setDescription(dto.getDescription());
        if (dto.getSpecifications() != null) instrument.setSpecifications(dto.getSpecifications());
        if (dto.getImageUrl() != null) instrument.setImageUrl(dto.getImageUrl());
        if (dto.getStatus() != null) {
            try {
                instrument.setStatus(Instrument.InstrumentStatus.valueOf(dto.getStatus().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("无效的状态值");
            }
        }

        instrument = instrumentRepository.save(instrument);
        return convertToDTO(instrument);
    }

    @Transactional
    public void deleteInstrument(Long id) {
        Instrument instrument = instrumentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("仪器不存在"));
        instrumentRepository.delete(instrument);
    }

    @Transactional
    public InstrumentDTO updateStatus(Long id, String status) {
        Instrument instrument = instrumentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("仪器不存在"));

        try {
            instrument.setStatus(Instrument.InstrumentStatus.valueOf(status.toUpperCase()));
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("无效的状态值");
        }

        instrument = instrumentRepository.save(instrument);
        return convertToDTO(instrument);
    }

    public List<String> getAllLocations() {
        return instrumentRepository.findAllLocations();
    }

    public List<String> getAllModels() {
        return instrumentRepository.findAllModels();
    }

    private InstrumentDTO convertToDTO(Instrument instrument) {
        InstrumentDTO dto = new InstrumentDTO();
        dto.setId(instrument.getId());
        dto.setName(instrument.getName());
        dto.setModel(instrument.getModel());
        dto.setSerialNumber(instrument.getSerialNumber());
        dto.setLocation(instrument.getLocation());
        dto.setStatus(instrument.getStatus().name());
        dto.setDescription(instrument.getDescription());
        dto.setSpecifications(instrument.getSpecifications());
        dto.setImageUrl(instrument.getImageUrl());
        dto.setCreatedAt(instrument.getCreatedAt());
        dto.setUpdatedAt(instrument.getUpdatedAt());
        return dto;
    }
}
