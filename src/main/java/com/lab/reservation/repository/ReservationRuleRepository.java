package com.lab.reservation.repository;

import com.lab.reservation.entity.ReservationRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReservationRuleRepository extends JpaRepository<ReservationRule, Long> {

    @Query("SELECT r FROM ReservationRule r ORDER BY r.createdAt DESC")
    Optional<ReservationRule> findLatestRule();
}
