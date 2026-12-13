package com.cxcordex.pennypilot;

import com.cxcordex.pennypilot.entity.UserEntity;
import com.cxcordex.pennypilot.repository.CategoryRepository;
import com.cxcordex.pennypilot.repository.ExpenseRepository;
import com.cxcordex.pennypilot.repository.IncomeRepository;
import com.cxcordex.pennypilot.repository.UserRepository;
import com.cxcordex.pennypilot.security.JwtTokenProvider;
import com.cxcordex.pennypilot.security.UserPrincipal;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private IncomeRepository incomeRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        expenseRepository.deleteAll();
        incomeRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void signupLoginAndEmailVerificationShouldWork() throws Exception {
        String signupPayload = objectMapper.writeValueAsString(Map.of(
                "fullName", "Aarav Mehta",
                "email", "aarav@example.com",
                "password", "StrongPass@123"
        ));

        MvcResult signupRes = mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("aarav@example.com"))
                .andExpect(jsonPath("$.user.emailVerified").value(false))
                .andReturn();

        JsonNode json = objectMapper.readTree(signupRes.getResponse().getContentAsString());
        String token = json.get("token").asText();
        assertThat(jwtTokenProvider.isValid(token)).isTrue();

        // Default categories seeded for new user
        mockMvc.perform(get("/api/v1/categories")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(16));

        // Duplicate email rejected with 409
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupPayload))
                .andExpect(status().isConflict());

        // Login succeeds
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "aarav@example.com",
                                "password", "StrongPass@123"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        // Incorrect password rejected with 401
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "aarav@example.com",
                                "password", "WrongPass@123"
                        ))))
                .andExpect(status().isUnauthorized());

        // Verify email using stored token
        UserEntity user = userRepository.findByEmailIgnoreCase("aarav@example.com").orElseThrow();
        mockMvc.perform(post("/api/v1/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", user.getVerificationToken()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(userRepository.findByEmailIgnoreCase("aarav@example.com").orElseThrow().isEmailVerified()).isTrue();
    }

    @Test
    void weakPasswordAndUnauthorizedRequestsShouldBeRejected() throws Exception {
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Weak User",
                                "email", "weak@example.com",
                                "password", "weak"
                        ))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/dashboard"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/dashboard")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());

        String expiredJwt = Jwts.builder()
                .subject("expired@example.com")
                .claim("uid", 999L)
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(Keys.hmacShaKeyFor(
                        "test-jwt-secret-key-at-least-32-characters-long-123456".getBytes(StandardCharsets.UTF_8)))
                .compact();

        mockMvc.perform(get("/api/v1/dashboard")
                        .header("Authorization", "Bearer " + expiredJwt))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Session expired. Please sign in again."));
    }
}
