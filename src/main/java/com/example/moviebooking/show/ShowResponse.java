package com.example.moviebooking.show;

import java.time.LocalDateTime;

record ShowResponse(Long id, String movie, String theatre, String city, String screen, LocalDateTime startsAt) {

    static ShowResponse from(Show show) {
        var screen = show.getScreen();
        var theatre = screen.getTheatre();
        return new ShowResponse(show.getId(), show.getMovie().getTitle(), theatre.getName(), theatre.getCity(),
                screen.getName(), show.getStartsAt());
    }
}
