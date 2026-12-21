package com.example.hotel.dto;

import jakarta.validation.constraints.NotBlank;

public record ReleaseRequest(@NotBlank String requestId) {
}