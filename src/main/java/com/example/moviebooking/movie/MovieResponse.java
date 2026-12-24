package com.example.moviebooking.movie;

record MovieResponse(Long id, String title, String genre, String language, int durationMinutes) {

    static MovieResponse from(Movie movie) {
        return new MovieResponse(movie.getId(), movie.getTitle(), movie.getGenre(), movie.getLanguage(),
                movie.getDurationMinutes());
    }
}
