package com.dio.voicebudget.dto;

import java.math.BigDecimal;
import java.util.Map;

public record BudgetSummaryResponse(
        BigDecimal totalIncome,
        BigDecimal totalExpenses,
        BigDecimal netBalance,
        BigDecimal incomeCommitmentPercentage,
        long totalTransactions,
        Map<String, BigDecimal> expensesByCategory
) {
}
