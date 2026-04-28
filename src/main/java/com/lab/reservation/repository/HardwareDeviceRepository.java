package com.lab.reservation.repository;

import com.lab.reservation.entity.HardwareDevice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface HardwareDeviceRepository extends JpaRepository<HardwareDevice, Long> {

    Optional<HardwareDevice> findByDeviceId(String deviceId);

    Optional<HardwareDevice> findByApiKey(String apiKey);

    boolean existsByDeviceId(String deviceId);
}
