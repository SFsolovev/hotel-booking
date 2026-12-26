package com.example.booking.dto;

import com.example.booking.entity.Role;
import com.example.booking.entity.User;

public record UserResponse(Long id, String username, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getRole());
    }
}