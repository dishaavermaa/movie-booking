package com.example.moviebooking.show;

import com.example.moviebooking.common.NotFoundException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
class ShowService {

    private final ShowRepository shows;
    private final ShowSeatRepository showSeats;
    private final Clock clock;

    ShowService(ShowRepository shows, ShowSeatRepository showSeats, Clock clock) {
        this.shows = shows;
        this.showSeats = showSeats;
        this.clock = clock;
    }

    List<ShowResponse> search(Long movieId, String city, LocalDate date) {
        return shows.search(movieId, city, date.atStartOfDay(), date.plusDays(1).atStartOfDay()).stream()
                .map(ShowResponse::from)
                .toList();
    }

    List<ShowSeatResponse> seatMap(Long showId) {
        if (!shows.existsById(showId)) {
            throw new NotFoundException("Show " + showId + " not found");
        }
        var now = LocalDateTime.now(clock);
        return showSeats.findSeatMap(showId).stream()
                .map(seat -> ShowSeatResponse.from(seat, now))
                .toList();
    }
}
