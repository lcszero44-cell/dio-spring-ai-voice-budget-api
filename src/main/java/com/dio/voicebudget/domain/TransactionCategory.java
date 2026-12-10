package com.dio.voicebudget.domain;

import java.text.Normalizer;
import java.util.Locale;

public enum TransactionCategory {
    ALIMENTACAO("Alimentação"),
    TRANSPORTE("Transporte"),
    MORADIA("Moradia"),
    LAZER("Lazer"),
    SAUDE("Saúde"),
    OUTROS("Outros");

    private final String displayName;

    TransactionCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Resolve a categoria informada pela IA ou pelo usuário (incluindo sinônimos em português/inglês).
     * Se não houver correspondência direta, tenta inferir pela descrição ou retorna OUTROS.
     */
    public static TransactionCategory resolve(String rawCategory, String fallbackDescription) {
        TransactionCategory parsed = parseOrNull(rawCategory);
        if (parsed != null) {
            return parsed;
        }
        TransactionCategory inferred = inferFromText(fallbackDescription);
        return inferred != null ? inferred : OUTROS;
    }

    public static TransactionCategory parseOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = normalize(value);
        return switch (normalized) {
            case "ALIMENTACAO", "FOOD", "GROCERIES", "COMIDA", "MERCADO", "SUPERMERCADO", "RESTAURANTE", "LANCHE", "CAFE" -> ALIMENTACAO;
            case "TRANSPORTE", "TRANSPORT", "AUTO", "UBER", "COMBUSTIVEL", "GASOLINA", "ONIBUS", "METRO", "ESTACIONAMENTO" -> TRANSPORTE;
            case "MORADIA", "HOUSING", "ALUGUEL", "CONDOMINIO", "ENERGIA", "LUZ", "AGUA", "INTERNET", "CASA" -> MORADIA;
            case "LAZER", "LEISURE", "ENTERTAINMENT", "CINEMA", "VIAGEM", "SHOW", "STREAMING", "JOGOS" -> LAZER;
            case "SAUDE", "HEALTH", "PHARMA", "FARMACIA", "MEDICO", "CONSULTA", "REMEDIO", "EXAME", "ACADEMIA" -> SAUDE;
            case "OUTROS", "OTHER", "GERAL", "SALARIO", "RENDA" -> OUTROS;
            default -> inferFromText(normalized);
        };
    }

    public static TransactionCategory inferFromText(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = normalize(text);
        if (containsAny(normalized, "MERCADO", "SUPERMERCADO", "RESTAURANTE", "ALMOCO", "JANTAR", "IFOOD", "PADARIA", "LANCHE", "CAFE", "PIZZA", "ALIMENT")) {
            return ALIMENTACAO;
        }
        if (containsAny(normalized, "UBER", "99", "GASOLINA", "COMBUSTIVEL", "POSTO", "ONIBUS", "METRO", "PASSAGEM", "ESTACIONAMENTO", "PEDAGIO", "TRANSPORT", "OFICINA")) {
            return TRANSPORTE;
        }
        if (containsAny(normalized, "ALUGUEL", "CONDOMINIO", "LUZ", "ENERGIA", "AGUA", "INTERNET", "IPTU", "MORADIA", "CASA", "APARTAMENTO")) {
            return MORADIA;
        }
        if (containsAny(normalized, "CINEMA", "NETFLIX", "SPOTIFY", "SHOW", "VIAGEM", "HOTEL", "BAR", "LAZER", "JOGO", "INGRESSO")) {
            return LAZER;
        }
        if (containsAny(normalized, "FARMACIA", "DROGARIA", "REMEDIO", "MEDICAMENTO", "MEDICO", "CONSULTA", "HOSPITAL", "DENTISTA", "EXAME", "PLANO DE SAUDE", "SAUDE", "ACADEMIA")) {
            return SAUDE;
        }
        return null;
    }

    private static boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String input) {
        return Normalizer.normalize(input.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
    }
}
