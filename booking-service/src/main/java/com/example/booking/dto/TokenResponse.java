package com.example.booking.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}