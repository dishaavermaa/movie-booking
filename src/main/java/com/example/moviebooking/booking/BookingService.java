package com.example.moviebooking.booking;

import com.example.moviebooking.common.GoneException;
import com.example.moviebooking.common.NotFoundException;
import com.example.moviebooking.show.ShowSeat;
import com.example.moviebooking.show.ShowSeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
class BookingService {

    private static final String REFERENCE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final BookingRepository bookings;
    private final SeatHoldRepository holds;
    private final ShowSeatRepository showSeats;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    BookingService(BookingRepository bookings, SeatHoldRepository holds, ShowSeatRepository showSeats, Clock clock) {
        this.bookings = bookings;
        this.holds = holds;
        this.showSeats = showSeats;
        this.clock = clock;
    }

    @Transactional
    BookingResponse confirm(Long holdId) {
        var hold = holds.lockById(holdId)
                .orElseThrow(() -> new NotFoundException("Hold " + holdId + " not found"));
        var booking = bookings.findByHoldId(holdId).orElseGet(() -> book(hold));
        return BookingResponse.from(booking);
    }

    private Booking book(SeatHold hold) {
        var seats = showSeats.lockAll(showSeats.findIdsByHold(hold.getId()));
        var now = LocalDateTime.now(clock);
        if (hold.isExpired(now)) {
            throw new GoneException("Hold " + hold.getId() + " has expired");
        }
        seats.forEach(ShowSeat::book);
        return bookings.save(new Booking(newReference(), hold, seats, now));
    }

    private String newReference() {
        return random.ints(8, 0, REFERENCE_CHARS.length())
                .mapToObj(i -> String.valueOf(REFERENCE_CHARS.charAt(i)))
                .collect(Collectors.joining());
    }
}
