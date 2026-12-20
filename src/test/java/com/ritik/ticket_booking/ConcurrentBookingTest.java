package com.ritik.ticket_booking;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.ritik.ticket_booking.dto.BookingRequest;
import com.ritik.ticket_booking.model.Event;
import com.ritik.ticket_booking.model.Seat;
import com.ritik.ticket_booking.model.User;
import com.ritik.ticket_booking.repository.BookingRepository;
import com.ritik.ticket_booking.repository.EventRepository;
import com.ritik.ticket_booking.repository.SeatRepository;
import com.ritik.ticket_booking.repository.UserRepository;
import com.ritik.ticket_booking.service.BookingService;

@SpringBootTest
class ConcurrentBookingTest {

    @Autowired private BookingService bookingService;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private SeatRepository seatRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private UserRepository userRepository;

    private Event event;
    private Seat seat;
    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setName("Test User");
        user.setEmail("test-" + UUID.randomUUID() + "@example.com");
        user = userRepository.save(user);

        event = new Event();
        event.setName("Concurrency Test Event");
        event.setVenue("Test Hall");
        event.setEventDate(LocalDateTime.now().plusDays(1));
        event = eventRepository.save(event);

        seat = new Seat();
        seat.setEvent(event);
        seat.setSeatNumber("T1");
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
        userRepository.deleteById(user.getId());
    }

    @Test
    void onlyOneBookingSucceedsWhenManyPeopleBookTheSameSeat() throws Exception {
        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger refused = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    bookingService.bookSeat(new BookingRequest(user.getId(), seat.getId()));
                    success.incrementAndGet();
                } catch (Exception e) {
                    refused.incrementAndGet();
                }
            });
        }

        ready.await();
        start.countDown();
        pool.shutdown();
        pool.awaitTermination(30, TimeUnit.SECONDS);

        System.out.println("SUCCESS = " + success.get() + ", REFUSED = " + refused.get());
        assertEquals(1, success.get());
        assertEquals(threads - 1, refused.get());
    }
}