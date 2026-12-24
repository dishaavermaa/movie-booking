package com.example.moviebooking.booking;

import com.example.moviebooking.IntegrationTest;
import com.example.moviebooking.MutableClock;
import com.example.moviebooking.ShowFixture;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.util.List;

import static com.example.moviebooking.ShowFixture.SHOW_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class BookingIntegrationTest {

    private static final String EMAIL = "asha@example.com";

    @Autowired
    MockMvc mvc;
    @Autowired
    MutableClock clock;
    @Autowired
    ShowFixture fixture;
    @Autowired
    HoldService holds;
    @Autowired
    JdbcTemplate jdbc;

    Long first;
    Long second;

    @BeforeEach
    void setUp() {
        fixture.reset();
        first = fixture.seatIds(2).get(0);
        second = fixture.seatIds(2).get(1);
    }

    @Test
    void holdConfirmAndCancel() throws Exception {
        var holdId = holdSeats(first, second);
        expectSeatMap("HELD", "HELD", "AVAILABLE");

        var reference = JsonPath.<String>read(body(confirm(holdId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seats", contains("A1", "A2")))
                .andExpect(jsonPath("$.totalAmount").value(500.0))), "$.reference");
        expectSeatMap("BOOKED", "BOOKED", "AVAILABLE");

        confirm(holdId).andExpect(status().isOk()).andExpect(jsonPath("$.reference").value(reference));
        assertThat(fixture.count("bookings")).isEqualTo(1);

        cancel(reference).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        expectSeatMap("AVAILABLE", "AVAILABLE", "AVAILABLE");

        mvc.perform(get("/api/bookings").param("email", EMAIL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].reference", contains(reference)))
                .andExpect(jsonPath("$[0].status").value("CANCELLED"))
                .andExpect(jsonPath("$[0].seats", contains("A1", "A2")));
    }

    @Test
    void cancelledSeatsCanBeBookedAgain() throws Exception {
        var reference = JsonPath.<String>read(body(confirm(holdSeats(first))), "$.reference");
        cancel(reference);

        confirm(holdSeats(first)).andExpect(status().isOk());

        assertThat(fixture.count("bookings")).isEqualTo(2);
        assertThat(fixture.storedStatus(first)).isEqualTo("BOOKED");
    }

    @Test
    void holdsNothingWhenOneSeatIsTaken() throws Exception {
        holdSeats(first);

        hold(first, second)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("One or more seats are not available"));

        assertThat(fixture.storedStatus(second)).isEqualTo("AVAILABLE");
    }

    @Test
    void expiredHoldIsAvailableBeforeCleanupRuns() throws Exception {
        var expired = holdSeats(first);
        clock.advance(Duration.ofMinutes(5));

        assertThat(fixture.storedStatus(first)).isEqualTo("HELD");
        expectSeatMap("AVAILABLE", "AVAILABLE", "AVAILABLE");

        var current = holdSeats(first);
        confirm(expired).andExpect(status().isGone());
        confirm(current).andExpect(status().isOk());
    }

    @Test
    void cleanupReleasesExpiredHoldsOnly() throws Exception {
        var expired = holdSeats(first);
        clock.advance(Duration.ofMinutes(3));
        holdSeats(second);
        clock.advance(Duration.ofMinutes(2));

        holds.releaseExpired();

        assertThat(fixture.storedStatus(first)).isEqualTo("AVAILABLE");
        assertThat(fixture.storedStatus(second)).isEqualTo("HELD");
        confirm(expired).andExpect(status().isGone());
    }

    @Test
    void cannotCancelWithinTwoHoursOfTheShow() throws Exception {
        var reference = JsonPath.<String>read(body(confirm(holdSeats(first))), "$.reference");
        clock.set(fixture.startsAt().minusMinutes(119));

        cancel(reference).andExpect(status().isConflict());

        assertThat(fixture.storedStatus(first)).isEqualTo("BOOKED");
    }

    @Test
    void unknownHoldAndBookingAreNotFound() throws Exception {
        confirm(999999).andExpect(status().isNotFound());
        cancel("NOPE").andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"showSeatIds\": [], \"customerEmail\": \"asha@example.com\"}",
            "{\"showSeatIds\": [1, 2, 3, 4, 5, 6, 7], \"customerEmail\": \"asha@example.com\"}",
            "{\"showSeatIds\": [1], \"customerEmail\": \"not-an-email\"}",
            "{\"customerEmail\": \"asha@example.com\"}"
    })
    void rejectsInvalidHoldRequests(String json) throws Exception {
        postHold(json).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.length()").value(1));
    }

    @Test
    void aSeatAppearsOncePerShow() {
        assertThatThrownBy(() -> jdbc.update(
                "insert into show_seats (show_id, seat_id, price) select show_id, seat_id, price from show_seats where id = ?",
                first)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private int holdSeats(Long... ids) throws Exception {
        return JsonPath.read(body(hold(ids).andExpect(status().isCreated())), "$.id");
    }

    private ResultActions hold(Long... ids) throws Exception {
        return postHold("{\"showSeatIds\": %s, \"customerEmail\": \"%s\"}".formatted(List.of(ids), EMAIL));
    }

    private ResultActions postHold(String json) throws Exception {
        return mvc.perform(post("/api/shows/{id}/holds", SHOW_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions confirm(int holdId) throws Exception {
        return mvc.perform(post("/api/holds/{id}/confirm", holdId));
    }

    private ResultActions cancel(String reference) throws Exception {
        return mvc.perform(post("/api/bookings/{reference}/cancel", reference));
    }

    private void expectSeatMap(String... statuses) throws Exception {
        mvc.perform(get("/api/shows/{id}/seats", SHOW_ID))
                .andExpect(jsonPath("$[0:3].status", contains(statuses)));
    }

    private String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
