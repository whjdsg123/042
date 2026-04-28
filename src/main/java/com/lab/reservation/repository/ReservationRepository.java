package com.lab.reservation.repository;

import com.lab.reservation.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByStudentId(Long studentId);

    List<Reservation> findByInstrumentId(Long instrumentId);

    List<Reservation> findByStatus(Reservation.ReservationStatus status);

    @Query("SELECT r FROM Reservation r WHERE r.instrument.id = :instrumentId " +
           "AND r.status IN :statuses " +
           "AND ((r.startTime <= :endTime AND r.endTime >= :startTime))")
    List<Reservation> findConflictingReservations(
            @Param("instrumentId") Long instrumentId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("statuses") List<Reservation.ReservationStatus> statuses
    );

    @Query("SELECT r FROM Reservation r JOIN r.instrument i WHERE " +
           "(:instrumentName IS NULL OR LOWER(i.name) LIKE LOWER(CONCAT('%', :instrumentName, '%'))) AND " +
           "(:instrumentModel IS NULL OR LOWER(i.model) LIKE LOWER(CONCAT('%', :instrumentModel, '%'))) AND " +
           "(:location IS NULL OR LOWER(i.location) LIKE LOWER(CONCAT('%', :location, '%'))) AND " +
           "(:status IS NULL OR r.status = :status)")
    List<Reservation> searchReservations(
            @Param("instrumentName") String instrumentName,
            @Param("instrumentModel") String instrumentModel,
            @Param("location") String location,
            @Param("status") Reservation.ReservationStatus status
    );

    @Query("SELECT r FROM Reservation r WHERE r.startTime >= :startDate AND r.startTime < :endDate")
    List<Reservation> findByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT r FROM Reservation r WHERE r.status = :status AND r.startTime <= :checkTime")
    List<Reservation> findExpiredReservations(@Param("status") Reservation.ReservationStatus status, @Param("checkTime") LocalDateTime checkTime);

    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.instrument.id = :instrumentId AND r.status IN :statuses")
    long countByInstrumentIdAndStatusIn(@Param("instrumentId") Long instrumentId, @Param("statuses") List<Reservation.ReservationStatus> statuses);

    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.student.id = :studentId AND r.status IN :statuses")
    long countByStudentIdAndStatusIn(@Param("studentId") Long studentId, @Param("statuses") List<Reservation.ReservationStatus> statuses);

    @Query("SELECT r FROM Reservation r WHERE r.status = 'APPROVED' " +
           "AND r.startTime BETWEEN :now AND :reminderTime " +
           "AND r.notified = false")
    List<Reservation> findReservationsForReminder(@Param("now") LocalDateTime now, @Param("reminderTime") LocalDateTime reminderTime);
}
