package com.example.moviebooking.booking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByHoldId(Long holdId);
}
