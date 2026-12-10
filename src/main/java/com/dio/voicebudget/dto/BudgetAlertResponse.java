package com.dio.voicebudget.dto;

import java.math.BigDecimal;
import java.util.List;

public record BudgetAlertResponse(
        BigDecimal monthlyLimit,
        BigDecimal totalExpenses,
        BigDecimal remainingBudget,
        BigDecimal usagePercentage,
        String alertLevel,
        String message,
        List<String> recommendations
) {
}
