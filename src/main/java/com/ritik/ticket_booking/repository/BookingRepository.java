package com.ritik.ticket_booking.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ritik.ticket_booking.model.Booking;

public interface BookingRepository extends JpaRepository<Booking, Long> {
}