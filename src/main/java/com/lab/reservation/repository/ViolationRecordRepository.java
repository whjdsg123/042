package com.lab.reservation.repository;

import com.lab.reservation.entity.ViolationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ViolationRecordRepository extends JpaRepository<ViolationRecord, Long> {

    List<ViolationRecord> findByUserId(Long userId);

    List<ViolationRecord> findByStatus(ViolationRecord.ViolationStatus status);

    List<ViolationRecord> findByViolationType(ViolationRecord.ViolationType type);

    @Query("SELECT v FROM ViolationRecord v WHERE v.violationTime BETWEEN :startDate AND :endDate")
    List<ViolationRecord> findByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
}
