package com.ritik.ticket_booking.dto;

import com.ritik.ticket_booking.model.User;

public record UserResponse(Long id, String name, String email) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail());
    }
}
