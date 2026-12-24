package com.example.moviebooking.booking;

import com.example.moviebooking.IntegrationTest;
import com.example.moviebooking.ShowFixture;
import com.example.moviebooking.common.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;

import static com.example.moviebooking.ShowFixture.SHOW_ID;
import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class ConcurrencyIntegrationTest {

    private static final int THREADS = 50;

    @Autowired
    HoldService holds;
    @Autowired
    BookingService bookings;
    @Autowired
    ShowFixture fixture;

    @BeforeEach
    void setUp() {
        fixture.reset();
    }

    @Test
    void onlyOneOfFiftyThreadsHoldsTheSeat() throws Exception {
        var seat = fixture.seatIds(1).getFirst();

        var results = runTogether(i -> hold(i, Set.of(seat)));

        assertOneWinner(results);
        assertThat(fixture.count("seat_holds")).isEqualTo(1);
        assertThat(fixture.storedStatus(seat)).isEqualTo("HELD");
    }

    @Test
    void overlappingRequestsInOppositeOrderDoNotDeadlock() throws Exception {
        var ids = fixture.seatIds(6);

        var results = runTogether(i -> hold(i, new LinkedHashSet<>(i % 2 == 0 ? ids : ids.reversed())));

        assertOneWinner(results);
    }

    @Test
    void concurrentConfirmsCreateOneBooking() throws Exception {
        var hold = hold(0, Set.copyOf(fixture.seatIds(2)));

        var results = runTogether(i -> bookings.confirm(hold.id()).reference());

        assertThat(results).hasSize(THREADS).allMatch(results.getFirst()::equals);
        assertThat(fixture.count("bookings")).isEqualTo(1);
    }

    private HoldResponse hold(int customer, Set<Long> seatIds) {
        return holds.hold(SHOW_ID, new HoldRequest(seatIds, "customer" + customer + "@example.com"));
    }

    private void assertOneWinner(List<Object> results) {
        assertThat(results).filteredOn(HoldResponse.class::isInstance).hasSize(1);
        assertThat(results).filteredOn(ConflictException.class::isInstance).hasSize(THREADS - 1);
    }

    private List<Object> runTogether(IntFunction<Object> action) throws Exception {
        var ready = new CountDownLatch(THREADS);
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(THREADS)) {
            var futures = new ArrayList<Future<Object>>();
            for (int i = 0; i < THREADS; i++) {
                int n = i;
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return action.apply(n);
                }));
            }
            ready.await();
            start.countDown();

            var results = new ArrayList<>();
            for (var future : futures) {
                try {
                    results.add(future.get(30, TimeUnit.SECONDS));
                } catch (ExecutionException e) {
                    results.add(e.getCause());
                }
            }
            return results;
        }
    }
}
