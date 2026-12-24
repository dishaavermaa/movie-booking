package com.example.moviebooking.movie;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/movies")
class MovieController {

    private final MovieService service;

    MovieController(MovieService service) {
        this.service = service;
    }

    @GetMapping
    List<MovieResponse> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    MovieResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}
