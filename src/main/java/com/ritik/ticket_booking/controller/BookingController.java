package com.ritik.ticket_booking.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ritik.ticket_booking.dto.BookingRequest;
import com.ritik.ticket_booking.model.Booking;
import com.ritik.ticket_booking.repository.BookingRepository;
import com.ritik.ticket_booking.service.BookingService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final BookingRepository bookingRepository;

    public BookingController(BookingService bookingService, BookingRepository bookingRepository) {
        this.bookingService = bookingService;
        this.bookingRepository = bookingRepository;
    }

    // The logged-in user (from the JWT) books the seat: nobody can book as someone else.
    @PostMapping
    public Booking book(@AuthenticationPrincipal Long userId, @Valid @RequestBody BookingRequest request) {
        return bookingService.bookSeat(userId, request.seatId());
    }

    // Only the logged-in user's own bookings.
    @GetMapping
    public List<Booking> myBookings(@AuthenticationPrincipal Long userId) {
        return bookingRepository.findByUserIdOrderByBookedAtDesc(userId);
    }
}
