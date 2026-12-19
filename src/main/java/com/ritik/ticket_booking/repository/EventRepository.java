package com.ritik.ticket_booking.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ritik.ticket_booking.model.Event;

public interface EventRepository extends JpaRepository<Event, Long> {
}