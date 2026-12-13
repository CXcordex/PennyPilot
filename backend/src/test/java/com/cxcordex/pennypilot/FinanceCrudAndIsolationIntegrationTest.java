package com.cxcordex.pennypilot;

import com.cxcordex.pennypilot.repository.CategoryRepository;
import com.cxcordex.pennypilot.repository.ExpenseRepository;
import com.cxcordex.pennypilot.repository.IncomeRepository;
import com.cxcordex.pennypilot.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FinanceCrudAndIsolationIntegrationTest {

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

    private String tokenA;
    private String tokenB;

    @BeforeEach
    void setUp() throws Exception {
        expenseRepository.deleteAll();
        incomeRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();
        tokenA = registerAndGetToken("User Alpha", "alpha@example.com");
        tokenB = registerAndGetToken("User Beta", "beta@example.com");
    }

    private String registerAndGetToken(String name, String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", name,
                                "email", email,
                                "password", "SecurePass@123"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void crudDashboardFilteringAndUserIsolationShouldWork() throws Exception {
        // User A creates custom INCOME and EXPENSE categories
        MvcResult incCatRes = mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Consulting",
                                "type", "INCOME",
                                "icon", "💼"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long incCatId = objectMapper.readTree(incCatRes.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate category rejected with 409
        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "consulting",
                                "type", "INCOME",
                                "icon", "💼"
                        ))))
                .andExpect(status().isConflict());

        MvcResult expCatRes = mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Cloud Hosting",
                                "type", "EXPENSE",
                                "icon", "☁️"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long expCatId = objectMapper.readTree(expCatRes.getResponse().getContentAsString()).get("id").asLong();

        // Cross-type category assignment rejected
        mockMvc.perform(post("/api/v1/income")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Wrong Type",
                                "categoryId", expCatId,
                                "amount", 1000,
                                "date", "2026-12-01"
                        ))))
                .andExpect(status().isBadRequest());

        // Create Income and Expense for User A
        MvcResult incomeRes = mockMvc.perform(post("/api/v1/income")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "December Retainer",
                                "categoryId", incCatId,
                                "amount", 50000.00,
                                "date", "2026-12-05",
                                "description", "Monthly retainer"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long incomeId = objectMapper.readTree(incomeRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult expenseRes = mockMvc.perform(post("/api/v1/expense")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Server Bill",
                                "categoryId", expCatId,
                                "amount", 12500.50,
                                "date", "2026-12-06",
                                "description", "VPS hosting"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long expenseId = objectMapper.readTree(expenseRes.getResponse().getContentAsString()).get("id").asLong();

        // Update income amount
        mockMvc.perform(put("/api/v1/income/" + incomeId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "December Retainer Updated",
                                "categoryId", incCatId,
                                "amount", 60000.00,
                                "date", "2026-12-05",
                                "description", "Updated amount"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(60000.00));

        // Dashboard reflects exact arithmetic: 60000 - 12500.50 = 47499.50
        mockMvc.perform(get("/api/v1/dashboard")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(60000.00))
                .andExpect(jsonPath("$.totalExpense").value(12500.50))
                .andExpect(jsonPath("$.totalBalance").value(47499.50))
                .andExpect(jsonPath("$.recentTransactions.length()").value(2));

        // Transaction filtering
        mockMvc.perform(get("/api/v1/transactions")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("type", "ALL")
                        .param("minAmount", "10000")
                        .param("maxAmount", "70000")
                        .param("keyword", "Retainer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.totalIncome").value(60000.00));

        // Invalid range rejected
        mockMvc.perform(get("/api/v1/transactions")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("startDate", "2026-12-10")
                        .param("endDate", "2026-12-01"))
                .andExpect(status().isBadRequest());

        // USER DATA ISOLATION: User B cannot read, edit, or delete User A's records
        mockMvc.perform(get("/api/v1/income/" + incomeId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/expense/" + expenseId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/categories/" + incCatId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/income/" + incomeId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/expense/" + expenseId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/dashboard").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBalance").value(0));

        // Category deletion protection + safe reassignment
        mockMvc.perform(delete("/api/v1/categories/" + expCatId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest());

        // Find another EXPENSE category for User A to reassign
        MvcResult expCats = mockMvc.perform(get("/api/v1/categories")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("type", "EXPENSE"))
                .andReturn();
        JsonNode catsNode = objectMapper.readTree(expCats.getResponse().getContentAsString());
        long fallbackExpCatId = -1;
        for (JsonNode c : catsNode) {
            if (c.get("id").asLong() != expCatId) {
                fallbackExpCatId = c.get("id").asLong();
                break;
            }
        }

        mockMvc.perform(delete("/api/v1/categories/" + expCatId)
                        .header("Authorization", "Bearer " + tokenA)
                        .param("reassignToCategoryId", String.valueOf(fallbackExpCatId)))
                .andExpect(status().isNoContent());

        // Expense now points to fallback category
        mockMvc.perform(get("/api/v1/expense/" + expenseId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(fallbackExpCatId));
    }
}
