package com.example.moviebooking.booking;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

record HoldRequest(
        @NotNull @Size(min = 1, max = 6) Set<@NotNull Long> showSeatIds,
        @NotBlank @Email @Size(max = 254) String customerEmail) {
}
