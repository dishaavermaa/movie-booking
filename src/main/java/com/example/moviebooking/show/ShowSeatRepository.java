package com.example.moviebooking.show;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ShowSeatRepository extends JpaRepository<ShowSeat, Long> {

    @Query("""
            select ss from ShowSeat ss
            join fetch ss.seat s
            where ss.show.id = :showId
            order by s.rowLabel, s.seatNumber
            """)
    List<ShowSeat> findSeatMap(Long showId);
}
