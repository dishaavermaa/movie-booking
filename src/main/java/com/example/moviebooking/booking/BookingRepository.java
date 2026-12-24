package com.example.moviebooking.booking;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByHoldId(Long holdId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.reference = :reference")
    Optional<Booking> lockByReference(String reference);

    @EntityGraph(attributePaths = {"show.movie", "show.screen.theatre", "seats.seat"})
    List<Booking> findByCustomerEmailOrderByCreatedAtDesc(String email);
}
