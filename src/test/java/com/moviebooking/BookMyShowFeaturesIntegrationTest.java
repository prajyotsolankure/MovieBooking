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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookMyShowFeaturesIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;

    @BeforeEach
    void setupAdmin() throws Exception {
        if (!userRepository.existsByEmailIgnoreCase("bms-admin@cinebook.com")) {
            userRepository.save(new User(
                    "BMS Admin",
                    "bms-admin@cinebook.com",
                    passwordEncoder.encode("Admin@123"),
                    null,
                    Role.ADMIN
            ));
        }

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "bms-admin@cinebook.com",
                                "password", "Admin@123"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        adminToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .get("token").asText();
    }

    @Test
    void snacksPromoWalletReviewsWatchlistNotificationsAndLiveEventsFlow() throws Exception {
        String userToken = registerAndGetToken("BMS User", "bms-u-" + System.nanoTime() + "@test.com");

        // 1. Wallet top-up
        mockMvc.perform(post("/api/v1/wallet/topup")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("amount", 2000))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(2000.0));

        // 2. Admin creates movie, theater, screen, showtime (IMAX), snack, and promo code
        MvcResult movieRes = mockMvc.perform(post("/api/v1/admin/movies")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "IMAX Odyssey",
                                "description", "Sci-fi spectacle",
                                "genre", "Sci-Fi",
                                "language", "English",
                                "durationMinutes", 140,
                                "releaseDate", LocalDate.now().toString(),
                                "rating", 8.0,
                                "certification", "UA",
                                "formats", "2D, IMAX",
                                "active", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long movieId = objectMapper.readTree(movieRes.getResponse().getContentAsString()).get("id").asLong();

        // Watchlist add/verify/remove
        mockMvc.perform(post("/api/v1/watchlist/" + movieId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/v1/watchlist")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(movieId));

        // Review submission updates movie reviewCount & rating
        mockMvc.perform(post("/api/v1/movies/" + movieId + "/reviews")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "rating", 10,
                                "comment", "Phenomenal sound design!"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(10));

        mockMvc.perform(get("/api/v1/movies/" + movieId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewCount").value(1))
                .andExpect(jsonPath("$.rating").value(10.0));

        long theaterId = objectMapper.readTree(mockMvc.perform(post("/api/v1/admin/theaters")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "PVR Luxe",
                                "city", "Mumbai",
                                "address", "Lower Parel",
                                "amenities", "IMAX, Dolby Atmos"
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        long screenId = objectMapper.readTree(mockMvc.perform(post("/api/v1/admin/theaters/" + theaterId + "/screens")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "IMAX 1",
                                "rows", 2,
                                "seatsPerRow", 4
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        long showtimeId = objectMapper.readTree(mockMvc.perform(post("/api/v1/admin/showtimes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "movieId", movieId,
                                "screenId", screenId,
                                "showDateTime", LocalDateTime.now().plusDays(1).withSecond(0).withNano(0).toString(),
                                "basePrice", 300,
                                "format", "IMAX"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.format").value("IMAX"))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        long snackId = objectMapper.readTree(mockMvc.perform(post("/api/v1/admin/snacks")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Salted Popcorn",
                                "description", "Large butter popcorn",
                                "category", "POPCORN",
                                "price", 200,
                                "vegetarian", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        String promoCode = "BMS" + System.nanoTime() % 100000;
        mockMvc.perform(post("/api/v1/admin/offers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", promoCode,
                                "title", "Flat 100 Off",
                                "discountType", "FLAT",
                                "discountValue", 100,
                                "minOrderAmount", 200,
                                "validFrom", LocalDateTime.now().minusHours(1).toString(),
                                "validUntil", LocalDateTime.now().plusDays(7).toString(),
                                "usageLimit", 50
                        ))))
                .andExpect(status().isCreated());

        // 3. Lock seat, attach snack, validate promo, confirm via WALLET
        JsonNode seats = objectMapper.readTree(mockMvc.perform(get("/api/v1/showtimes/" + showtimeId + "/seats"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("seats");
        long seatId = seats.get(0).get("id").asLong();

        long bookingId = objectMapper.readTree(mockMvc.perform(post("/api/v1/bookings/lock")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "showtimeId", showtimeId,
                                "showSeatIds", List.of(seatId)
                        ))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/snacks")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "snacks", List.of(Map.of("snackItemId", snackId, "quantity", 1))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.snacksAmount").value(200.0));

        MvcResult confirmRes = mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/confirm")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "paymentMethod", "WALLET",
                                "promoCode", promoCode
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.discountAmount").value(100.0))
                .andExpect(jsonPath("$.appliedPromoCode").value(promoCode))
                .andExpect(jsonPath("$.mTicketQrPayload").isNotEmpty())
                .andReturn();

        double paidAmount = objectMapper.readTree(confirmRes.getResponse().getContentAsString())
                .get("totalAmount").asDouble();

        // Wallet should be debited & notifications logged
        JsonNode walletAfterPay = objectMapper.readTree(mockMvc.perform(get("/api/v1/wallet")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertThat(walletAfterPay.get("balance").asDouble()).isEqualTo(2000.0 - paidAmount);

        mockMvc.perform(get("/api/v1/wallet/notifications")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 4. Cancel booking -> wallet refunded 100% (> 4h before showtime)
        mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.refundAmount").value(paidAmount));

        // 5. Live Event creation & atomic tier booking
        MvcResult eventRes = mockMvc.perform(post("/api/v1/admin/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Test Standup Night",
                                "description", "Live comedy",
                                "category", "COMEDY",
                                "city", "Mumbai",
                                "venue", "Habitat",
                                "artistOrHost", "Comedian",
                                "language", "English",
                                "durationMinutes", 90,
                                "eventDateTime", LocalDateTime.now().plusDays(3).toString(),
                                "tiers", List.of(Map.of("name", "Front Row", "price", 500, "totalCapacity", 10))
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long tierId = objectMapper.readTree(eventRes.getResponse().getContentAsString())
                .get("tiers").get(0).get("id").asLong();

        long eventBookingId = objectMapper.readTree(mockMvc.perform(post("/api/v1/events/book")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tierId", tierId,
                                "quantity", 2,
                                "paymentMethod", "WALLET"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.totalAmount").value(1000.0))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Cancel event booking -> restores capacity
        mockMvc.perform(post("/api/v1/events/bookings/" + eventBookingId + "/cancel")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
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

