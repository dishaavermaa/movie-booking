package com.example.moviebooking.show;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/shows")
class ShowController {

    private final ShowService service;

    ShowController(ShowService service) {
        this.service = service;
    }

    @GetMapping
    List<ShowResponse> search(@RequestParam Long movieId, @RequestParam String city, @RequestParam LocalDate date) {
        return service.search(movieId, city, date);
    }

    @GetMapping("/{id}/seats")
    List<ShowSeatResponse> seatMap(@PathVariable Long id) {
        return service.seatMap(id);
    }
}
