package com.ritik.ticket_booking.security;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.ritik.ticket_booking.model.Role;
import com.ritik.ticket_booking.model.User;
import com.ritik.ticket_booking.repository.UserRepository;

/**
 * Decides who is an admin: the emails in ADMIN_EMAILS (comma separated).
 * On startup it gives those users the ADMIN role and everyone else USER,
 * so the setting is the single source of truth. New accounts get their role
 * when they register.
 */
@Component
public class AdminAccounts implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminAccounts.class);

    private final Set<String> adminEmails;
    private final UserRepository userRepository;

    public AdminAccounts(@Value("${app.admin-emails:}") String adminEmails, UserRepository userRepository) {
        this.adminEmails = Arrays.stream(adminEmails.split(","))
                .map(e -> e.trim().toLowerCase(Locale.ROOT))
                .filter(e -> !e.isEmpty())
                .collect(Collectors.toSet());
        this.userRepository = userRepository;
    }

    public Role roleFor(String email) {
        return email != null && adminEmails.contains(email.trim().toLowerCase(Locale.ROOT)) ? Role.ADMIN : Role.USER;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<User> users = userRepository.findAll();
        if (adminEmails.isEmpty()) {
            // No list configured: leave existing roles alone (only fill in missing ones).
            log.warn("ADMIN_EMAILS is not set, so no new admins were set up. Nobody can create events until it is.");
            users.stream().filter(u -> u.getRole() == null).forEach(u -> u.setRole(Role.USER));
        } else {
            users.forEach(u -> u.setRole(roleFor(u.getEmail())));
            log.info("Admin accounts: {}", adminEmails);
        }
        userRepository.saveAll(users);
    }
}
