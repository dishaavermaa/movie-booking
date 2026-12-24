package com.example.moviebooking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfig.class)
class SeedDataIntegrationTest {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void seedsMoviesTheatresAndAWeekOfShows() {
        var today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

        assertThat(count("select count(*) from movies")).isEqualTo(3);
        assertThat(count("select count(*) from theatres")).isEqualTo(2);
        assertThat(count("select count(distinct date(starts_at)) from shows")).isEqualTo(7);
        assertThat(jdbc.queryForObject("select min(date(starts_at)) from shows", LocalDate.class)).isEqualTo(today);
    }

    @Test
    void createsOneRowPerSeatPerShow() {
        assertThat(count("select count(*) from show_seats"))
                .isEqualTo(count("select count(*) from shows sh join seats s on s.screen_id = sh.screen_id"))
                .isPositive();
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }
}
