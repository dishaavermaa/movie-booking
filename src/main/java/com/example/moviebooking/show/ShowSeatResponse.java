package com.example.moviebooking.show;

import java.math.BigDecimal;
import java.time.LocalDateTime;

record ShowSeatResponse(Long showSeatId, String row, int number, BigDecimal price, SeatStatus status) {

    static ShowSeatResponse from(ShowSeat showSeat, LocalDateTime now) {
        var seat = showSeat.getSeat();
        return new ShowSeatResponse(showSeat.getId(), seat.getRowLabel(), seat.getSeatNumber(), showSeat.getPrice(),
                showSeat.statusAt(now));
    }
}
