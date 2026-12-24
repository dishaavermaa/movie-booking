package com.example.moviebooking;

import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.util.List;

public class ShowFixture {

    public static final long SHOW_ID = 30;

    private final JdbcTemplate jdbc;
    private final MutableClock clock;

    ShowFixture(JdbcTemplate jdbc, MutableClock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public void reset() {
        jdbc.update("delete from booking_seats");
        jdbc.update("delete from bookings");
        jdbc.update("update show_seats set status = 'AVAILABLE', hold_id = null, held_until = null "
                + "where status <> 'AVAILABLE'");
        jdbc.update("delete from seat_holds");
        clock.set(startsAt().minusHours(6));
    }

    public LocalDateTime startsAt() {
        return jdbc.queryForObject("select starts_at from shows where id = ?", LocalDateTime.class, SHOW_ID);
    }

    public List<Long> seatIds(int count) {
        return jdbc.queryForList("select id from show_seats where show_id = ? order by id limit ?", Long.class,
                SHOW_ID, count);
    }

    public String storedStatus(Long showSeatId) {
        return jdbc.queryForObject("select status from show_seats where id = ?", String.class, showSeatId);
    }

    public int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }
}
