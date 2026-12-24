package com.example.moviebooking.movie;

import com.example.moviebooking.common.NotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
class MovieService {

    private final MovieRepository movies;

    MovieService(MovieRepository movies) {
        this.movies = movies;
    }

    List<MovieResponse> list() {
        return movies.findAll(Sort.by("title")).stream().map(MovieResponse::from).toList();
    }

    MovieResponse get(Long id) {
        return movies.findById(id)
                .map(MovieResponse::from)
                .orElseThrow(() -> new NotFoundException("Movie " + id + " not found"));
    }
}
