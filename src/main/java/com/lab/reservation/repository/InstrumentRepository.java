package com.lab.reservation.repository;

import com.lab.reservation.entity.Instrument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InstrumentRepository extends JpaRepository<Instrument, Long> {

    List<Instrument> findByStatus(Instrument.InstrumentStatus status);

    List<Instrument> findByLocation(String location);

    List<Instrument> findByModel(String model);

    @Query("SELECT i FROM Instrument i WHERE " +
           "(:name IS NULL OR LOWER(i.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:model IS NULL OR LOWER(i.model) LIKE LOWER(CONCAT('%', :model, '%'))) AND " +
           "(:location IS NULL OR LOWER(i.location) LIKE LOWER(CONCAT('%', :location, '%'))) AND " +
           "(:status IS NULL OR i.status = :status)")
    List<Instrument> searchInstruments(
            @Param("name") String name,
            @Param("model") String model,
            @Param("location") String location,
            @Param("status") Instrument.InstrumentStatus status
    );

    @Query("SELECT DISTINCT i.location FROM Instrument i")
    List<String> findAllLocations();

    @Query("SELECT DISTINCT i.model FROM Instrument i")
    List<String> findAllModels();
}
