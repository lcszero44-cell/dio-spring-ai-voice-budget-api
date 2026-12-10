package com.dio.voicebudget;

import com.dio.voicebudget.domain.TransactionCategory;
import com.dio.voicebudget.domain.TransactionType;
import com.dio.voicebudget.dto.CreateTransactionRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class VoiceBudgetIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Deve criar transações via REST, filtrar por categoria e calcular resumo consolidado em H2 offline")
    void shouldCreateFilterAndSummarizeTransactionsOffline() throws Exception {
        CreateTransactionRequest income = new CreateTransactionRequest(
                "Salário mensal", new BigDecimal("5000.00"), TransactionType.INCOME, TransactionCategory.OUTROS
        );
        CreateTransactionRequest expense = new CreateTransactionRequest(
                "Supermercado mensal", new BigDecimal("1000.00"), TransactionType.EXPENSE, TransactionCategory.ALIMENTACAO
        );

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(income)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("INCOME"));

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(expense)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("ALIMENTACAO"));

        mockMvc.perform(get("/api/transactions")
                        .param("type", "EXPENSE")
                        .param("category", "ALIMENTACAO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].description").value("Supermercado mensal"));

        mockMvc.perform(get("/api/transactions/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(5000.00))
                .andExpect(jsonPath("$.totalExpenses").value(1000.00))
                .andExpect(jsonPath("$.netBalance").value(4000.00))
                .andExpect(jsonPath("$.incomeCommitmentPercentage").value(20.00));
    }

    @Test
    @DisplayName("Deve retornar ProblemDetail 400 quando DTO falha na Bean Validation")
    void shouldReturnProblemDetailWhenValidationFails() throws Exception {
        CreateTransactionRequest invalid = new CreateTransactionRequest(
                "", new BigDecimal("-25.00"), null, null
        );

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Error"))
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors.amount").exists())
                .andExpect(jsonPath("$.errors.type").exists());
    }
}
