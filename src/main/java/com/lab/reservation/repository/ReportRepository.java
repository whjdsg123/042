package com.lab.reservation.repository;

import com.lab.reservation.entity.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReportRepository extends JpaRepository<Report, Long> {

    Optional<Report> findByReservationId(Long reservationId);

    List<Report> findByStudentId(Long studentId);

    List<Report> findByStatus(Report.ReportStatus status);

    List<Report> findByReviewedById(Long reviewerId);
}
