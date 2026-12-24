package com.example.moviebooking.booking;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

record BookingResponse(String reference, BookingStatus status, String customerEmail, String movie, String theatre,
                       String screen, LocalDateTime startsAt, List<String> seats, BigDecimal totalAmount,
                       LocalDateTime createdAt) {

    static BookingResponse from(Booking booking) {
        var show = booking.getShow();
        var screen = show.getScreen();
        return new BookingResponse(booking.getReference(), booking.getStatus(), booking.getCustomerEmail(),
                show.getMovie().getTitle(), screen.getTheatre().getName(), screen.getName(), show.getStartsAt(),
                booking.getSeats().stream().map(s -> s.getSeat().label()).toList(),
                booking.getTotalAmount(), booking.getCreatedAt());
    }
}
