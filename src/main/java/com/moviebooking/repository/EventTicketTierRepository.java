package com.moviebooking.repository;

import com.moviebooking.entity.EventTicketTier;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface EventTicketTierRepository extends JpaRepository<EventTicketTier, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM EventTicketTier t JOIN FETCH t.liveEvent WHERE t.id = :id")
    Optional<EventTicketTier> findByIdForUpdate(@Param("id") Long id);
}

