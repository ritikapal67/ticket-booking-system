package com.ritik.ticket_booking.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.ritik.ticket_booking.model.Event;
import com.ritik.ticket_booking.repository.EventRepository;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventRepository eventRepository;

    public EventController(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    // Admins only (see SecurityConfig).
    @PostMapping
    public Event createEvent(@RequestBody Event event) {
        if (event.getName() == null || event.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event name is required");
        }
        if (event.getVenue() == null || event.getVenue().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Venue is required");
        }
        if (event.getEventDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event date and time are required");
        }
        event.setId(null);
        event.setName(event.getName().trim());
        event.setVenue(event.getVenue().trim());
        return eventRepository.save(event);
    }

    @GetMapping
    public List<Event> getAllEvents() {
        return eventRepository.findAll();
    }
}
