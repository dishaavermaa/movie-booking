package com.example.moviebooking.show;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface ShowSeatRepository extends JpaRepository<ShowSeat, Long> {

    @Query("""
            select ss from ShowSeat ss
            join fetch ss.seat s
            where ss.show.id = :showId
            order by s.rowLabel, s.seatNumber
            """)
    List<ShowSeat> findSeatMap(Long showId);

    @Query("select ss.id from ShowSeat ss where ss.holdId = :holdId")
    List<Long> findIdsByHold(Long holdId);

    @Query("select ss.id from ShowSeat ss where ss.status = HELD and ss.heldUntil <= :now")
    List<Long> findExpiredIds(LocalDateTime now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ss from ShowSeat ss where ss.id in :ids order by ss.id")
    List<ShowSeat> lockAll(Collection<Long> ids);
}
