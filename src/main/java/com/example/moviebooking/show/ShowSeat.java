package com.example.moviebooking.show;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;import jakarta.persistence.Enumerated;import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "show_seats")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class ShowSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Show show;

    @ManyToOne(fetch = FetchType.LAZY)
    private Seat seat;

    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    private SeatStatus status;

    private Long holdId;
    private LocalDateTime heldUntil;

    public SeatStatus statusAt(LocalDateTime now) {
        return isHoldExpired(now) ? SeatStatus.AVAILABLE : status;
    }

    public void hold(Long holdId, LocalDateTime until) {
        status = SeatStatus.HELD;
        this.holdId = holdId;
        heldUntil = until;
    }

    public void book() {
        status = SeatStatus.BOOKED;
        holdId = null;
        heldUntil = null;
    }

    public void release() {
        status = SeatStatus.AVAILABLE;
        holdId = null;
        heldUntil = null;
    }

    public boolean isHoldExpired(LocalDateTime now) {
        return status == SeatStatus.HELD && !heldUntil.isAfter(now);
    }
}
