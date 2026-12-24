package com.example.moviebooking.booking;

import com.example.moviebooking.MutableClock;
import com.example.moviebooking.common.ConflictException;
import com.example.moviebooking.common.GoneException;
import com.example.moviebooking.common.NotFoundException;
import com.example.moviebooking.show.SeatStatus;
import com.example.moviebooking.show.Show;
import com.example.moviebooking.show.ShowSeat;
import com.example.moviebooking.show.ShowSeatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static com.example.moviebooking.booking.TestData.EMAIL;
import static com.example.moviebooking.booking.TestData.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    BookingRepository bookings;
    @Mock
    SeatHoldRepository holds;
    @Mock
    ShowSeatRepository showSeats;

    MutableClock clock = new MutableClock(ZoneOffset.UTC);
    BookingService service;
    Show show = TestData.show(1L, NOW.plusHours(6));
    ShowSeat seat = TestData.seat(1L, show);
    SeatHold hold = TestData.hold(7L, show, NOW.plusMinutes(5));

    @BeforeEach
    void setUp() {
        clock.set(NOW);
        service = new BookingService(bookings, holds, showSeats, clock);
        seat.hold(7L, hold.getExpiresAt());
    }

    @Test
    void confirmBooksTheHeldSeats() {
        givenHold();
        when(bookings.save(any())).thenAnswer(call -> call.getArgument(0));

        var response = service.confirm(7L);

        assertThat(response.reference()).matches("[A-Z2-9]{8}");
        assertThat(response.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(response.customerEmail()).isEqualTo(EMAIL);
        assertThat(response.seats()).containsExactly("A1");
        assertThat(response.totalAmount()).isEqualByComparingTo("250.00");
        assertThat(seat.getStatus()).isEqualTo(SeatStatus.BOOKED);
    }

    @Test
    void confirmingAgainReturnsTheExistingBooking() {
        var existing = new Booking("ABCD2345", hold, List.of(seat), NOW);
        when(holds.lockById(7L)).thenReturn(Optional.of(hold));
        when(bookings.findByHoldId(7L)).thenReturn(Optional.of(existing));
        clock.advance(Duration.ofMinutes(10));

        assertThat(service.confirm(7L).reference()).isEqualTo("ABCD2345");
        verify(bookings, never()).save(any());
    }

    @Test
    void confirmingAnExpiredHoldFails() {
        givenHold();
        clock.advance(Duration.ofMinutes(5));

        assertThatThrownBy(() -> service.confirm(7L)).isInstanceOf(GoneException.class);
        assertThat(seat.getStatus()).isNotEqualTo(SeatStatus.BOOKED);
        verify(bookings, never()).save(any());
    }

    @Test
    void confirmingAnUnknownHoldFails() {
        when(holds.lockById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirm(7L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void cancelFreesSeatsUpToTwoHoursBeforeTheShow() {
        var booking = givenBooking();
        when(showSeats.lockAll(List.of(1L))).thenReturn(List.of(seat));
        clock.set(show.getStartsAt().minusHours(2));

        assertThat(service.cancel("ABCD2345").status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(seat.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
    }

    @Test
    void cancelIsRejectedInsideTwoHours() {
        var booking = givenBooking();
        clock.set(show.getStartsAt().minusHours(2).plusSeconds(1));

        assertThatThrownBy(() -> service.cancel("ABCD2345")).isInstanceOf(ConflictException.class);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(seat.getStatus()).isEqualTo(SeatStatus.BOOKED);
    }

    @Test
    void cancellingAgainLeavesSeatsAlone() {
        givenBooking().cancel();

        assertThat(service.cancel("ABCD2345").status()).isEqualTo(BookingStatus.CANCELLED);
        verify(showSeats, never()).lockAll(any());
    }

    @Test
    void cancellingAnUnknownBookingFails() {
        when(bookings.lockByReference("NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cancel("NOPE")).isInstanceOf(NotFoundException.class);
    }

    private Booking givenBooking() {
        seat.book();
        var booking = new Booking("ABCD2345", hold, List.of(seat), NOW);
        when(bookings.lockByReference("ABCD2345")).thenReturn(Optional.of(booking));
        return booking;
    }

    private void givenHold() {
        when(holds.lockById(7L)).thenReturn(Optional.of(hold));
        when(bookings.findByHoldId(7L)).thenReturn(Optional.empty());
        when(showSeats.findIdsByHold(7L)).thenReturn(List.of(1L));
        when(showSeats.lockAll(List.of(1L))).thenReturn(List.of(seat));
    }
}
