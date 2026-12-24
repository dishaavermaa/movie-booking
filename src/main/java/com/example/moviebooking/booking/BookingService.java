package com.example.moviebooking.booking;

import com.example.moviebooking.common.ConflictException;
import com.example.moviebooking.common.GoneException;
import com.example.moviebooking.common.NotFoundException;
import com.example.moviebooking.show.ShowSeat;
import com.example.moviebooking.show.ShowSeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
class BookingService {

    private static final String REFERENCE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Duration CANCELLATION_CUTOFF = Duration.ofHours(2);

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

    @Transactional
    BookingResponse cancel(String reference) {
        var booking = bookings.lockByReference(reference)
                .orElseThrow(() -> new NotFoundException("Booking " + reference + " not found"));
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            var cutoff = booking.getShow().getStartsAt().minus(CANCELLATION_CUTOFF);
            if (LocalDateTime.now(clock).isAfter(cutoff)) {
                throw new ConflictException("Bookings can only be cancelled up to 2 hours before the show");
            }
            showSeats.lockAll(booking.getSeats().stream().map(ShowSeat::getId).toList()).forEach(ShowSeat::release);
            booking.cancel();
        }
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    List<BookingResponse> list(String email) {
        return bookings.findByCustomerEmailOrderByCreatedAtDesc(email).stream()
                .map(BookingResponse::from)
                .toList();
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
