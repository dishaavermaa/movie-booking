package com.example.moviebooking.show;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface ShowRepository extends JpaRepository<Show, Long> {

    @Query("""
            select s from Show s
            join fetch s.movie m
            join fetch s.screen sc
            join fetch sc.theatre t
            where m.id = :movieId and t.city = :city and s.startsAt >= :from and s.startsAt < :to
            order by s.startsAt, s.id
            """)
    List<Show> search(Long movieId, String city, LocalDateTime from, LocalDateTime to);
}
