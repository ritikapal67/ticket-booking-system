package com.ritik.ticket_booking.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ritik.ticket_booking.dto.BookingRequest;
import com.ritik.ticket_booking.model.Booking;
import com.ritik.ticket_booking.model.Seat;
import com.ritik.ticket_booking.model.SeatStatus;
import com.ritik.ticket_booking.model.User;
import com.ritik.ticket_booking.repository.BookingRepository;
import com.ritik.ticket_booking.repository.SeatRepository;
import com.ritik.ticket_booking.repository.UserRepository;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final SeatRepository seatRepository;
    private final UserRepository userRepository;

    public BookingService(BookingRepository bookingRepository,
                          SeatRepository seatRepository,
                          UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.seatRepository = seatRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Booking bookSeat(BookingRequest request) {
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Seat seat = seatRepository.findById(request.seatId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seat not found"));

        if (seat.getStatus() == SeatStatus.BOOKED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Seat is already booked");
        }

        seat.setStatus(SeatStatus.BOOKED);
        seatRepository.save(seat);

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setSeat(seat);
        return bookingRepository.save(booking);
    }
}