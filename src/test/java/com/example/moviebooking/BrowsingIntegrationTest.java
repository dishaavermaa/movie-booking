package com.example.moviebooking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class BrowsingIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void listsMovies() throws Exception {
        mvc.perform(get("/api/movies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Dangal", "Inception", "Spirited Away")));
    }

    @Test
    void unknownMovieIsNotFound() throws Exception {
        mvc.perform(get("/api/movies/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Movie 999 not found"));
    }

    @Test
    void filtersShowsByMovieCityAndDate() throws Exception {
        var date = LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(1);

        mvc.perform(get("/api/shows").param("movieId", "1").param("city", "Mumbai").param("date", date.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].startsAt", contains(date + "T10:00:00", date + "T18:30:00")))
                .andExpect(jsonPath("$[*].movie", everyItem(is("Inception"))))
                .andExpect(jsonPath("$[*].city", everyItem(is("Mumbai"))));
    }

    @Test
    void rejectsShowSearchWithoutDate() throws Exception {
        mvc.perform(get("/api/shows").param("movieId", "1").param("city", "Mumbai"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void showsSeatMap() throws Exception {
        mvc.perform(get("/api/shows/1/seats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(40)))
                .andExpect(jsonPath("$[0].row").value("A"))
                .andExpect(jsonPath("$[0].price").value(250.0))
                .andExpect(jsonPath("$[*].status", everyItem(is("AVAILABLE"))));
    }

    @Test
    void seatMapOfUnknownShowIsNotFound() throws Exception {
        mvc.perform(get("/api/shows/99999/seats")).andExpect(status().isNotFound());
    }
}
