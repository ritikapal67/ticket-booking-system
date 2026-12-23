package com.ritik.ticket_booking.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(unique = true, nullable = false)
    private String email;

    // BCrypt hash, never the plain password. Never sent back in JSON.
    @JsonIgnore
    private String password;

    // USER or ADMIN. Admins are the emails listed in ADMIN_EMAILS (see AdminAccounts).
    @Enumerated(EnumType.STRING)
    private Role role = Role.USER;

    @JsonIgnore
    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
