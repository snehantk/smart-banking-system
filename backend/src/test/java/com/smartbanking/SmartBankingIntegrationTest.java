package com.smartbanking;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
public class SmartBankingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String email, String password, String endpoint) throws Exception {
        Map<String, String> payload = new HashMap<String, String>();
        payload.put("email", email);
        payload.put("password", password);
        MvcResult result = mockMvc.perform(post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("token").asText();
    }

    @Test
    void testRegistrationValidationAndDuplicateEmail() throws Exception {
        Map<String, String> reg = new HashMap<String, String>();
        reg.put("fullName", "Kiran Verma");
        reg.put("email", "kiran.test@smartbank.demo");
        reg.put("phone", "9812345678");
        reg.put("password", "Secret@123");
        reg.put("confirmPassword", "Secret@123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("kiran.test@smartbank.demo"));

        // Duplicate email must return 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isConflict());
    }

    @Test
    void testBankingOperationsAndAtomicity() throws Exception {
        String aaravToken = loginAndGetToken("aarav@smartbank.demo", "Demo@123", "/api/auth/login");

        // Fetch Aarav's accounts
        MvcResult accRes = mockMvc.perform(get("/api/accounts")
                        .header("Authorization", "Bearer " + aaravToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))))
                .andReturn();
        JsonNode accounts = objectMapper.readTree(accRes.getResponse().getContentAsString());
        long savingsId = accounts.get(0).get("id").asLong();
        String targetAccNum = accounts.get(1).get("accountNumber").asText();

        // Deposit 5000
        Map<String, Object> dep = new HashMap<String, Object>();
        dep.put("accountId", savingsId);
        dep.put("amount", 5000);
        dep.put("description", "Integration test deposit");
        mockMvc.perform(post("/api/transactions/deposit")
                        .header("Authorization", "Bearer " + aaravToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dep)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionType").value("DEPOSIT"));

        // Withdraw exceeding balance must fail with 400
        Map<String, Object> overWithdraw = new HashMap<String, Object>();
        overWithdraw.put("accountId", savingsId);
        overWithdraw.put("amount", 99999999);
        mockMvc.perform(post("/api/transactions/withdraw")
                        .header("Authorization", "Bearer " + aaravToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overWithdraw)))
                .andExpect(status().isBadRequest());

        // Valid transfer
        Map<String, Object> transfer = new HashMap<String, Object>();
        transfer.put("senderAccountId", savingsId);
        transfer.put("receiverAccountNumber", targetAccNum);
        transfer.put("amount", 1000);
        transfer.put("description", "Test internal transfer");
        mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + aaravToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transfer)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionType").value("TRANSFER"));
    }

    @Test
    void testFinanceBudgetSavingsAndRoleAuthorization() throws Exception {
        String userToken = loginAndGetToken("priya@smartbank.demo", "Demo@123", "/api/auth/login");
        String adminToken = loginAndGetToken("admin@smartbank.demo", "Admin@123", "/api/auth/admin/login");

        // Normal user must be forbidden from admin endpoints
        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // Unauthenticated request must return 401
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized());

        // Admin succeeds on admin endpoints
        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCustomers", greaterThanOrEqualTo(2)));

        // Add expense & budget
        Map<String, Object> exp = new HashMap<String, Object>();
        exp.put("category", "Food");
        exp.put("amount", 1500);
        exp.put("description", "Test lunch");
        exp.put("recordDate", LocalDate.now().toString());
        mockMvc.perform(post("/api/finance/expenses")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(exp)))
                .andExpect(status().isCreated());

        Map<String, Object> budget = new HashMap<String, Object>();
        budget.put("category", "Food");
        budget.put("budgetAmount", 5000);
        budget.put("month", LocalDate.now().getMonthValue());
        budget.put("year", LocalDate.now().getYear());
        mockMvc.perform(post("/api/budgets")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(budget)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.spentAmount").value(1500.0));

        // Savings goal + contribution
        Map<String, Object> goal = new HashMap<String, Object>();
        goal.put("goalName", "Test Tablet");
        goal.put("targetAmount", 10000);
        goal.put("savedAmount", 2000);
        goal.put("targetDate", LocalDate.now().plusDays(60).toString());
        MvcResult goalRes = mockMvc.perform(post("/api/savings")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(goal)))
                .andExpect(status().isCreated())
                .andReturn();
        long goalId = objectMapper.readTree(goalRes.getResponse().getContentAsString()).get("id").asLong();

        Map<String, Object> contrib = new HashMap<String, Object>();
        contrib.put("amount", 8000);
        mockMvc.perform(post("/api/savings/" + goalId + "/contribute")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(contrib)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // Verify ownership isolation: Aarav cannot delete Priya's savings goal (403 Forbidden, not 401)
        String aaravToken = loginAndGetToken("aarav@smartbank.demo", "Demo@123", "/api/auth/login");
        mockMvc.perform(delete("/api/savings/" + goalId)
                        .header("Authorization", "Bearer " + aaravToken))
                .andExpect(status().isForbidden());

        // Verify report & admin CSV exports
        mockMvc.perform(get("/api/reports/export/csv")
                        .header("Authorization", "Bearer " + aaravToken))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BANK TRANSACTIONS")));

        mockMvc.perform(get("/api/admin/reports/csv")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SMART BANKING SYSTEM - ADMIN REPORT")));
    }
}
