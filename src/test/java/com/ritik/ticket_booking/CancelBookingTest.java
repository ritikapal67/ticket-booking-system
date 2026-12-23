package com.ritik.ticket_booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.ritik.ticket_booking.model.Booking;
import com.ritik.ticket_booking.model.Event;
import com.ritik.ticket_booking.model.Seat;
import com.ritik.ticket_booking.model.SeatStatus;
import com.ritik.ticket_booking.model.User;
import com.ritik.ticket_booking.repository.BookingRepository;
import com.ritik.ticket_booking.repository.EventRepository;
import com.ritik.ticket_booking.repository.SeatRepository;
import com.ritik.ticket_booking.repository.UserRepository;
import com.ritik.ticket_booking.service.BookingService;

@SpringBootTest
class CancelBookingTest {

    @Autowired private BookingService bookingService;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private SeatRepository seatRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private UserRepository userRepository;

    private User owner;
    private User stranger;
    private Event event;
    private Seat seat;

    @BeforeEach
    void setUp() {
        owner = userRepository.save(newUser("Owner"));
        stranger = userRepository.save(newUser("Stranger"));

        event = new Event();
        event.setName("Cancel Test Event");
        event.setVenue("Test Hall");
        event.setEventDate(LocalDateTime.now().plusDays(1));
        event = eventRepository.save(event);

        seat = new Seat();
        seat.setEvent(event);
        seat.setSeatNumber("C1");
        seat.setPrice(100);
        seat = seatRepository.save(seat);
    }

    @AfterEach
    void cleanUp() {
        bookingRepository.deleteAll(
                bookingRepository.findAll().stream()
                        .filter(b -> b.getSeat().getId().equals(seat.getId()))
                        .toList());
        seatRepository.deleteById(seat.getId());
        eventRepository.deleteById(event.getId());
        userRepository.deleteById(owner.getId());
        userRepository.deleteById(stranger.getId());
    }

    @Test
    void ownerCanCancelAndTheSeatBecomesAvailableAgain() {
        Booking booking = bookingService.bookSeat(owner.getId(), seat.getId());

        bookingService.cancelBooking(owner.getId(), booking.getId());

        assertFalse(bookingRepository.existsById(booking.getId()));
        assertEquals(SeatStatus.AVAILABLE, seatRepository.findById(seat.getId()).orElseThrow().getStatus());

        // Someone else can now book the freed seat.
        Booking rebooked = bookingService.bookSeat(stranger.getId(), seat.getId());
        assertEquals(stranger.getId(), rebooked.getUser().getId());
    }

    @Test
    void nobodyCanCancelSomeoneElsesBooking() {
        Booking booking = bookingService.bookSeat(owner.getId(), seat.getId());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> bookingService.cancelBooking(stranger.getId(), booking.getId()));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertTrue(bookingRepository.existsById(booking.getId()));
        assertEquals(SeatStatus.BOOKED, seatRepository.findById(seat.getId()).orElseThrow().getStatus());
    }

    @Test
    void cancellingAMissingBookingGivesNotFound() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> bookingService.cancelBooking(owner.getId(), -1L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    private static User newUser(String name) {
        User user = new User();
        user.setName(name);
        user.setEmail(name.toLowerCase() + "-" + UUID.randomUUID() + "@example.com");
        return user;
    }
}
