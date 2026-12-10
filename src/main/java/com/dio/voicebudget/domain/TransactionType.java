package com.dio.voicebudget.domain;

import java.text.Normalizer;
import java.util.Locale;

public enum TransactionType {
    INCOME,
    EXPENSE;

    public static TransactionType fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Tipo de transação obrigatório. Use INCOME ou EXPENSE.");
        }
        String normalized = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);

        return switch (normalized) {
            case "INCOME", "RECEITA", "ENTRADA", "GANHO", "SALARIO", "CREDITO" -> INCOME;
            case "EXPENSE", "DESPESA", "SAIDA", "GASTO", "DEBITO" -> EXPENSE;
            default -> throw new IllegalArgumentException(
                    "Tipo de transação inválido: '" + value + "'. Valores aceitos: INCOME ou EXPENSE.");
        };
    }
}
