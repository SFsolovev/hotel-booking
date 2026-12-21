package com.example.hotel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Запрос Booking Service на временную блокировку номера. requestId — ключ идемпотентности. */
public record AvailabilityRequest(
        @NotBlank String requestId,
        Long bookingId,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate) {
}