package com.example.moviebooking.booking;

import com.example.moviebooking.common.ConflictException;
import com.example.moviebooking.common.NotFoundException;
import com.example.moviebooking.show.SeatStatus;
import com.example.moviebooking.show.ShowRepository;
import com.example.moviebooking.show.ShowSeat;
import com.example.moviebooking.show.ShowSeatRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
class HoldService {

    private static final Duration HOLD_TIME = Duration.ofMinutes(5);

    private final ShowRepository shows;
    private final ShowSeatRepository showSeats;
    private final SeatHoldRepository holds;
    private final Clock clock;

    HoldService(ShowRepository shows, ShowSeatRepository showSeats, SeatHoldRepository holds, Clock clock) {
        this.shows = shows;
        this.showSeats = showSeats;
        this.holds = holds;
        this.clock = clock;
    }

    @Transactional
    HoldResponse hold(Long showId, HoldRequest request) {
        var show = shows.findById(showId)
                .orElseThrow(() -> new NotFoundException("Show " + showId + " not found"));

        var seats = showSeats.lockAll(request.showSeatIds());
        if (seats.size() != request.showSeatIds().size()
                || seats.stream().anyMatch(s -> !s.getShow().getId().equals(showId))) {
            throw new NotFoundException("One or more seats do not exist for show " + showId);
        }

        // Read the time after locking, since waiting for the lock can take a while.
        var now = LocalDateTime.now(clock);
        if (!show.getStartsAt().isAfter(now)) {
            throw new ConflictException("Show has already started");
        }
        if (seats.stream().anyMatch(s -> s.statusAt(now) != SeatStatus.AVAILABLE)) {
            throw new ConflictException("One or more seats are not available");
        }

        var hold = holds.save(new SeatHold(show, request.customerEmail(), now.plus(HOLD_TIME)));
        seats.forEach(s -> s.hold(hold.getId(), hold.getExpiresAt()));
        return HoldResponse.from(hold, seats);
    }

    @Scheduled(fixedRateString = "${app.hold-cleanup-interval}")
    @Transactional
    void releaseExpired() {
        var now = LocalDateTime.now(clock);
        // A seat may have been taken again between the lookup and the lock, so check it once more.
        showSeats.lockAll(showSeats.findExpiredIds(now)).stream()
                .filter(s -> s.isHoldExpired(now))
                .forEach(ShowSeat::release);
    }
}
