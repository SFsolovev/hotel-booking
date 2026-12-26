package com.example.booking.dto;

import com.example.booking.entity.Role;
import jakarta.validation.constraints.Size;

/** Частичное обновление: меняются только переданные поля. */
public record UserUpdateRequest(
        @Size(min = 3, max = 50) String username,
        @Size(min = 6, max = 100) String password,
        Role role) {
}