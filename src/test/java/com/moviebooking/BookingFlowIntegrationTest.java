package com.moviebooking;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.moviebooking.entity.User;
import com.moviebooking.entity.enums.Role;
import com.moviebooking.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;

    @BeforeEach
    void setupAdmin() throws Exception {
        if (!userRepository.existsByEmailIgnoreCase("admin-test@cinebook.com")) {
            userRepository.save(new User(
                    "Test Admin",
                    "admin-test@cinebook.com",
                    passwordEncoder.encode("Admin@123"),
                    null,
                    Role.ADMIN
            ));
        }

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin-test@cinebook.com",
                                "password", "Admin@123"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        adminToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .get("token").asText();
    }

    @Test
    void fullMovieToBookingConfirmAndCancelFlow() throws Exception {
        // 1. Unauthenticated access to protected endpoints fails with 401
        mockMvc.perform(get("/api/v1/bookings/my"))
                .andExpect(status().isUnauthorized());

        // 2. Register two users
        String user1Token = registerAndGetToken("User One", "u1-" + System.nanoTime() + "@test.com");
        String user2Token = registerAndGetToken("User Two", "u2-" + System.nanoTime() + "@test.com");

        // 3. Regular user cannot access admin endpoints (403)
        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isForbidden());

        // 4. Admin creates movie, theater, screen, and showtime
        MvcResult movieRes = mockMvc.perform(post("/api/v1/admin/movies")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Test Feature Film",
                                "description", "A high-stakes backend verification thriller.",
                                "genre", "Thriller",
                                "language", "English",
                                "durationMinutes", 120,
                                "releaseDate", LocalDate.now().toString(),
                                "rating", 8.5,
                                "certification", "UA",
                                "active", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long movieId = objectMapper.readTree(movieRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult theaterRes = mockMvc.perform(post("/api/v1/admin/theaters")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Test Multiplex",
                                "city", "Pune",
                                "address", "MG Road, Pune"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long theaterId = objectMapper.readTree(theaterRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult screenRes = mockMvc.perform(post("/api/v1/admin/theaters/" + theaterId + "/screens")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Screen 1",
                                "rows", 3,
                                "seatsPerRow", 4
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalSeats").value(12))
                .andReturn();
        long screenId = objectMapper.readTree(screenRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult showtimeRes = mockMvc.perform(post("/api/v1/admin/showtimes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "movieId", movieId,
                                "screenId", screenId,
                                "showDateTime", LocalDateTime.now().plusDays(1).withSecond(0).withNano(0).toString(),
                                "basePrice", 200
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.availableSeats").value(12))
                .andReturn();
        long showtimeId = objectMapper.readTree(showtimeRes.getResponse().getContentAsString()).get("id").asLong();

        // 5. Fetch seat map
        MvcResult seatMapRes = mockMvc.perform(get("/api/v1/showtimes/" + showtimeId + "/seats"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode seatsNode = objectMapper.readTree(seatMapRes.getResponse().getContentAsString()).get("seats");
        assertThat(seatsNode).hasSize(12);
        long seat1Id = seatsNode.get(0).get("id").asLong();
        long seat2Id = seatsNode.get(1).get("id").asLong();

        // 6. User 1 locks two seats
        MvcResult lockRes = mockMvc.perform(post("/api/v1/bookings/lock")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "showtimeId", showtimeId,
                                "showSeatIds", List.of(seat1Id, seat2Id)
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.seats.length()").value(2))
                .andReturn();
        long bookingId = objectMapper.readTree(lockRes.getResponse().getContentAsString()).get("id").asLong();

        // 7. User 2 cannot lock an already-locked seat (409 Conflict)
        mockMvc.perform(post("/api/v1/bookings/lock")
                        .header("Authorization", "Bearer " + user2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "showtimeId", showtimeId,
                                "showSeatIds", List.of(seat1Id)
                        ))))
                .andExpect(status().isConflict());

        // 8. User 1 confirms booking with UPI payment
        mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/confirm")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("paymentMethod", "UPI"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.payment.status").value("SUCCESS"));

        // 9. User 1 cancels booking -> payment refunded and seats released
        mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.payment.status").value("REFUNDED"));

        // 10. User 2 can now lock the released seat
        mockMvc.perform(post("/api/v1/bookings/lock")
                        .header("Authorization", "Bearer " + user2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "showtimeId", showtimeId,
                                "showSeatIds", List.of(seat1Id)
                        ))))
                .andExpect(status().isCreated());
    }

    private String registerAndGetToken(String name, String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", name,
                                "email", email,
                                "password", "Password@123"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }
}

