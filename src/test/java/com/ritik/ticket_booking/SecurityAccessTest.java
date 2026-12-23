package com.ritik.ticket_booking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.ritik.ticket_booking.model.Role;
import com.ritik.ticket_booking.model.User;
import com.ritik.ticket_booking.repository.EventRepository;
import com.ritik.ticket_booking.repository.UserRepository;
import com.ritik.ticket_booking.security.JwtService;

/** Login, register and who may call what: no login (401), normal user (403), admin (200). */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityAccessTest {

    private static final String EVENT_NAME = "Security Test Event " + UUID.randomUUID();
    private static final String EVENT_JSON =
            "{\"name\":\"" + EVENT_NAME + "\",\"venue\":\"Test Hall\",\"eventDate\":\"2027-01-01T10:00:00\"}";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    private User user;
    private User admin;
    private String registeredEmail;

    @BeforeEach
    void setUp() {
        user = userRepository.save(newUser("Plain User", Role.USER));
        admin = userRepository.save(newUser("Admin User", Role.ADMIN));
        registeredEmail = "register-" + UUID.randomUUID() + "@example.com";
    }

    @AfterEach
    void cleanUp() {
        eventRepository.findAll().stream()
                .filter(e -> EVENT_NAME.equals(e.getName()))
                .forEach(eventRepository::delete);
        userRepository.deleteById(user.getId());
        userRepository.deleteById(admin.getId());
        userRepository.findByEmail(registeredEmail).ifPresent(userRepository::delete);
    }

    @Test
    void anyoneCanBrowseEvents() throws Exception {
        mvc.perform(get("/api/events")).andExpect(status().isOk());
    }

    @Test
    void creatingAnEventWithoutLoginGives401() throws Exception {
        mvc.perform(post("/api/events").contentType(MediaType.APPLICATION_JSON).content(EVENT_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Please log in first"));
    }

    @Test
    void normalUserCannotCreateEvents() throws Exception {
        mvc.perform(post("/api/events").header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON).content(EVENT_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Only admins can do this"));
    }

    @Test
    void normalUserCannotAddSeats() throws Exception {
        mvc.perform(post("/api/events/1/seats").header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON).content("[{\"seatNumber\":\"Z9\",\"price\":1}]"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateEvents() throws Exception {
        mvc.perform(post("/api/events").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(EVENT_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(EVENT_NAME));
    }

    @Test
    void fakeTokenGives401() throws Exception {
        mvc.perform(get("/api/bookings").header("Authorization", "Bearer not.a.real.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerThenLogin() throws Exception {
        String body = "{\"name\":\"New Person\",\"email\":\"" + registeredEmail + "\",\"password\":\"secret123\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andExpect(jsonPath("$.user.password").doesNotExist());

        // Same email again is refused.
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + registeredEmail + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void wrongPasswordGives401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + user.getEmail() + "\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid email or password"));
    }

    @Test
    void tooShortPasswordGives400() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"email\":\"" + registeredEmail + "\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest());
    }

    private String bearer(User u) {
        return "Bearer " + jwtService.createToken(u);
    }

    private User newUser(String name, Role role) {
        User u = new User();
        u.setName(name);
        u.setEmail("security-" + UUID.randomUUID() + "@example.com");
        u.setPassword(passwordEncoder.encode("right-password"));
        u.setRole(role);
        return u;
    }
}
