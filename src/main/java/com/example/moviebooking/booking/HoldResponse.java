package com.example.moviebooking.booking;

import com.example.moviebooking.show.ShowSeat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

record HoldResponse(Long id, Long showId, List<String> seats, BigDecimal totalAmount, LocalDateTime expiresAt) {

    static HoldResponse from(SeatHold hold, List<ShowSeat> seats) {
        return new HoldResponse(hold.getId(), hold.getShow().getId(),
                seats.stream().map(s -> s.getSeat().label()).toList(),
                seats.stream().map(ShowSeat::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add),
                hold.getExpiresAt());
    }
}
