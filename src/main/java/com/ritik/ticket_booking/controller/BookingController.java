package com.ritik.ticket_booking.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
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

    // Cancel one of your own bookings; the seat becomes available again.
    @DeleteMapping("/{bookingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@AuthenticationPrincipal Long userId, @PathVariable Long bookingId) {
        bookingService.cancelBooking(userId, bookingId);
    }
}
