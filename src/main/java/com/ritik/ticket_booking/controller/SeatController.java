package com.ritik.ticket_booking.controller;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.ritik.ticket_booking.model.Event;
import com.ritik.ticket_booking.model.Seat;
import com.ritik.ticket_booking.model.SeatStatus;
import com.ritik.ticket_booking.repository.EventRepository;
import com.ritik.ticket_booking.repository.SeatRepository;

@RestController
@RequestMapping("/api/events/{eventId}/seats")
public class SeatController {

    private final SeatRepository seatRepository;
    private final EventRepository eventRepository;

    public SeatController(SeatRepository seatRepository, EventRepository eventRepository) {
        this.seatRepository = seatRepository;
        this.eventRepository = eventRepository;
    }

    // Admins only (see SecurityConfig).
    @PostMapping
    public List<Seat> addSeats(@PathVariable Long eventId, @RequestBody List<Seat> seats) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        if (seats == null || seats.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Add at least one seat");
        }

        Set<String> taken = new HashSet<>();
        seatRepository.findByEventId(eventId).forEach(s -> taken.add(s.getSeatNumber().toUpperCase()));

        for (Seat seat : seats) {
            String number = seat.getSeatNumber() == null ? "" : seat.getSeatNumber().trim();
            if (number.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Every seat needs a seat number");
            }
            if (seat.getPrice() < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Price cannot be negative");
            }
            if (!taken.add(number.toUpperCase())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Seat " + number + " already exists for this event");
            }
            seat.setId(null);
            seat.setVersion(null);
            seat.setSeatNumber(number);
            seat.setStatus(SeatStatus.AVAILABLE);
            seat.setEvent(event);
        }
        return seatRepository.saveAll(seats);
    }

    @GetMapping
    public List<Seat> getSeats(@PathVariable Long eventId) {
        return seatRepository.findByEventId(eventId);
    }
}
