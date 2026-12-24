package com.example.moviebooking.booking;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class BookingController {

    private final HoldService holds;
    private final BookingService bookings;

    BookingController(HoldService holds, BookingService bookings) {
        this.holds = holds;
        this.bookings = bookings;
    }

    @PostMapping("/shows/{showId}/holds")
    @ResponseStatus(HttpStatus.CREATED)
    HoldResponse hold(@PathVariable Long showId, @Valid @RequestBody HoldRequest request) {
        return holds.hold(showId, request);
    }

    @PostMapping("/holds/{holdId}/confirm")
    BookingResponse confirm(@PathVariable Long holdId) {
        return bookings.confirm(holdId);
    }
}
