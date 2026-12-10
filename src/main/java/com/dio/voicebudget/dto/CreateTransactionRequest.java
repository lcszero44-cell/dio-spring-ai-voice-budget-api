package com.dio.voicebudget.dto;

import com.dio.voicebudget.domain.TransactionCategory;
import com.dio.voicebudget.domain.TransactionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreateTransactionRequest(
        @NotBlank(message = "A descrição da transação é obrigatória.")
        String description,

        @NotNull(message = "O valor da transação é obrigatório.")
        @Positive(message = "O valor da transação deve ser maior que zero.")
        BigDecimal amount,

        @NotNull(message = "O tipo da transação (INCOME ou EXPENSE) é obrigatório.")
        TransactionType type,

        TransactionCategory category
) {
}
