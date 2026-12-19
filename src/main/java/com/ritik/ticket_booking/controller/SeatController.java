package com.ritik.ticket_booking.controller;

import com.ritik.ticket_booking.model.Event;
import com.ritik.ticket_booking.model.Seat;
import com.ritik.ticket_booking.repository.EventRepository;
import com.ritik.ticket_booking.repository.SeatRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/events/{eventId}/seats")
public class SeatController {

    private final SeatRepository seatRepository;
    private final EventRepository eventRepository;

    public SeatController(SeatRepository seatRepository, EventRepository eventRepository) {
        this.seatRepository = seatRepository;
        this.eventRepository = eventRepository;
    }

    @PostMapping
    public List<Seat> addSeats(@PathVariable Long eventId, @RequestBody List<Seat> seats) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        for (Seat seat : seats) {
            seat.setEvent(event);
        }
        return seatRepository.saveAll(seats);
    }

    @GetMapping
    public List<Seat> getSeats(@PathVariable Long eventId) {
        return seatRepository.findByEventId(eventId);
    }
}