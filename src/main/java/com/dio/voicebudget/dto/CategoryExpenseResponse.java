package com.dio.voicebudget.dto;

import com.dio.voicebudget.domain.TransactionCategory;

import java.math.BigDecimal;
import java.util.List;

public record CategoryExpenseResponse(
        TransactionCategory category,
        String categoryLabel,
        BigDecimal totalSpent,
        int transactionCount,
        List<TransactionResponse> transactions
) {
}
