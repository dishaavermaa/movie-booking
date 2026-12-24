package com.example.moviebooking.booking;

import com.example.moviebooking.movie.Movie;
import com.example.moviebooking.show.Screen;
import com.example.moviebooking.show.Seat;
import com.example.moviebooking.show.SeatStatus;
import com.example.moviebooking.show.Show;
import com.example.moviebooking.show.ShowSeat;
import com.example.moviebooking.show.Theatre;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

class TestData {

    static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 10, 12, 0);
    static final String EMAIL = "asha@example.com";

    static Show show(Long id, LocalDateTime startsAt) {
        var screen = new Screen(1L, new Theatre(1L, "Lakeside Cinema", "Bengaluru"), "Screen 1");
        return new Show(id, new Movie(1L, "Inception", "Sci-Fi", "English", 148), screen, startsAt);
    }

    static ShowSeat seat(Long id, Show show) {
        var seat = new Seat(id, show.getScreen(), "A", id.intValue());
        return new ShowSeat(id, show, seat, new BigDecimal("250.00"), SeatStatus.AVAILABLE, null, null);
    }

    static SeatHold hold(Long id, Show show, LocalDateTime expiresAt) {
        var hold = new SeatHold(show, EMAIL, expiresAt);
        ReflectionTestUtils.setField(hold, "id", id);
        return hold;
    }
}
