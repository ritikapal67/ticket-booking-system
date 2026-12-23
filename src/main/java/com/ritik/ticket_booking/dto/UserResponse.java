package com.ritik.ticket_booking.dto;

import com.ritik.ticket_booking.model.User;

public record UserResponse(Long id, String name, String email, String role) {
    public static UserResponse from(User user) {
        String role = user.getRole() != null ? user.getRole().name() : "USER";
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), role);
    }
}
