package com.ritik.ticket_booking.dto;

import jakarta.validation.constraints.NotNull;

// The user comes from the JWT token, so the client only says which seat.
public record BookingRequest(@NotNull Long seatId) {
}
