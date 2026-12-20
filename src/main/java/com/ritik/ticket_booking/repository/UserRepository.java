package com.ritik.ticket_booking.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ritik.ticket_booking.model.User;

public interface UserRepository extends JpaRepository<User, Long> {
}