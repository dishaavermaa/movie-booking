package com.example.moviebooking.booking;

import com.example.moviebooking.MutableClock;
import com.example.moviebooking.common.ConflictException;
import com.example.moviebooking.common.NotFoundException;
import com.example.moviebooking.show.SeatStatus;
import com.example.moviebooking.show.Show;
import com.example.moviebooking.show.ShowRepository;
import com.example.moviebooking.show.ShowSeat;
import com.example.moviebooking.show.ShowSeatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.example.moviebooking.booking.TestData.EMAIL;
import static com.example.moviebooking.booking.TestData.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HoldServiceTest {

    @Mock
    ShowRepository shows;
    @Mock
    ShowSeatRepository showSeats;
    @Mock
    SeatHoldRepository holds;

    MutableClock clock = new MutableClock(ZoneOffset.UTC);
    HoldService service;
    Show show = TestData.show(1L, NOW.plusHours(6));
    ShowSeat first = TestData.seat(1L, show);
    ShowSeat second = TestData.seat(2L, show);

    @BeforeEach
    void setUp() {
        clock.set(NOW);
        service = new HoldService(shows, showSeats, holds, clock);
    }

    @Test
    void holdsAllSeatsForFiveMinutes() {
        givenLocked(first, second);
        givenHoldsAreSavedWithId(7L);

        var response = hold(1L, 2L);

        assertThat(response.expiresAt()).isEqualTo(NOW.plusMinutes(5));
        assertThat(response.seats()).containsExactly("A1", "A2");
        assertThat(response.totalAmount()).isEqualByComparingTo("500.00");
        assertThat(List.of(first, second)).allSatisfy(seat -> {
            assertThat(seat.statusAt(NOW)).isEqualTo(SeatStatus.HELD);
            assertThat(seat.getHoldId()).isEqualTo(7L);
        });
    }

    @Test
    void holdsNothingWhenOneSeatIsTaken() {
        second.hold(3L, NOW.plusMinutes(1));
        givenLocked(first, second);

        assertThatThrownBy(() -> hold(1L, 2L)).isInstanceOf(ConflictException.class);

        assertThat(first.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
        assertThat(second.getHoldId()).isEqualTo(3L);
        verify(holds, never()).save(any());
    }

    @Test
    void rejectsBookedSeat() {
        first.book();
        givenLocked(first);

        assertThatThrownBy(() -> hold(1L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void takesOverSeatAsSoonAsItsHoldExpires() {
        first.hold(3L, NOW.plusMinutes(5));
        givenLocked(first);
        givenHoldsAreSavedWithId(7L);

        clock.advance(Duration.ofMinutes(5).minusSeconds(1));
        assertThatThrownBy(() -> hold(1L)).isInstanceOf(ConflictException.class);

        clock.advance(Duration.ofSeconds(1));
        hold(1L);
        assertThat(first.getHoldId()).isEqualTo(7L);
    }

    @Test
    void rejectsShowThatHasStarted() {
        clock.set(show.getStartsAt());
        givenLocked(first);

        assertThatThrownBy(() -> hold(1L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void rejectsSeatFromAnotherShow() {
        givenLocked(TestData.seat(1L, TestData.show(2L, NOW.plusHours(6))));

        assertThatThrownBy(() -> hold(1L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void rejectsUnknownSeat() {
        givenLocked(first);

        assertThatThrownBy(() -> hold(1L, 99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void cleanupReleasesOnlySeatsStillExpiredAfterLocking() {
        first.hold(3L, NOW);
        second.hold(4L, NOW.plusMinutes(5));
        when(showSeats.findExpiredIds(NOW)).thenReturn(List.of(1L, 2L));
        when(showSeats.lockAll(List.of(1L, 2L))).thenReturn(List.of(first, second));

        service.releaseExpired();

        assertThat(first.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
        assertThat(first.getHoldId()).isNull();
        assertThat(second.getStatus()).isEqualTo(SeatStatus.HELD);
    }

    private HoldResponse hold(Long... ids) {
        return service.hold(1L, new HoldRequest(Set.of(ids), EMAIL));
    }

    private void givenLocked(ShowSeat... seats) {
        when(shows.findById(1L)).thenReturn(Optional.of(show));
        when(showSeats.lockAll(any())).thenReturn(List.of(seats));
    }

    private void givenHoldsAreSavedWithId(Long id) {
        when(holds.save(any())).thenAnswer(call -> {
            SeatHold hold = call.getArgument(0);
            ReflectionTestUtils.setField(hold, "id", id);
            return hold;
        });
    }
}
