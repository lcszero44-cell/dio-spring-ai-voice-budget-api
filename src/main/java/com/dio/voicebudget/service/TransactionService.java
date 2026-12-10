package com.dio.voicebudget.service;

import com.dio.voicebudget.domain.Transaction;
import com.dio.voicebudget.domain.TransactionCategory;
import com.dio.voicebudget.domain.TransactionType;
import com.dio.voicebudget.dto.BudgetAlertResponse;
import com.dio.voicebudget.dto.BudgetSummaryResponse;
import com.dio.voicebudget.dto.CategoryExpenseResponse;
import com.dio.voicebudget.dto.CreateTransactionRequest;
import com.dio.voicebudget.dto.TransactionResponse;
import com.dio.voicebudget.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TransactionService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal WARNING_THRESHOLD = BigDecimal.valueOf(80);
    private static final BigDecimal CRITICAL_THRESHOLD = BigDecimal.valueOf(100);

    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public TransactionResponse create(CreateTransactionRequest request) {
        validateAmount(request.amount());
        if (request.description() == null || request.description().isBlank()) {
            throw new IllegalArgumentException("A descrição da transação não pode estar vazia.");
        }
        if (request.type() == null) {
            throw new IllegalArgumentException("O tipo da transação (INCOME ou EXPENSE) é obrigatório.");
        }

        TransactionCategory resolvedCategory = request.category() != null
                ? request.category()
                : TransactionCategory.resolve(null, request.description());

        Transaction transaction = new Transaction(
                request.description().trim(),
                request.amount().setScale(2, RoundingMode.HALF_UP),
                request.type(),
                resolvedCategory
        );

        Transaction saved = transactionRepository.save(transaction);
        return TransactionResponse.from(saved);
    }

    @Transactional
    public TransactionResponse createFromTool(String description, BigDecimal amount, String rawType, String rawCategory) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("A descrição da transação é obrigatória.");
        }
        validateAmount(amount);
        TransactionType type = TransactionType.fromString(rawType);
        TransactionCategory category = TransactionCategory.resolve(rawCategory, description);

        Transaction transaction = new Transaction(
                description.trim(),
                amount.setScale(2, RoundingMode.HALF_UP),
                type,
                category
        );

        return TransactionResponse.from(transactionRepository.save(transaction));
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> list(TransactionType type, TransactionCategory category) {
        List<Transaction> transactions;
        if (type != null && category != null) {
            transactions = transactionRepository.findAllByTypeAndCategoryOrderByCreatedAtDesc(type, category);
        } else if (type != null) {
            transactions = transactionRepository.findAllByTypeOrderByCreatedAtDesc(type);
        } else if (category != null) {
            transactions = transactionRepository.findAllByCategoryOrderByCreatedAtDesc(category);
        } else {
            transactions = transactionRepository.findAllByOrderByCreatedAtDesc();
        }
        return transactions.stream().map(TransactionResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BudgetSummaryResponse getSummary() {
        BigDecimal totalIncome = safeAmount(transactionRepository.sumAmountByType(TransactionType.INCOME));
        BigDecimal totalExpenses = safeAmount(transactionRepository.sumAmountByType(TransactionType.EXPENSE));
        BigDecimal netBalance = totalIncome.subtract(totalExpenses).setScale(2, RoundingMode.HALF_UP);

        BigDecimal commitmentPercentage;
        if (totalIncome.compareTo(BigDecimal.ZERO) > 0) {
            commitmentPercentage = totalExpenses
                    .multiply(HUNDRED)
                    .divide(totalIncome, 2, RoundingMode.HALF_UP);
        } else if (totalExpenses.compareTo(BigDecimal.ZERO) > 0) {
            commitmentPercentage = HUNDRED.setScale(2, RoundingMode.HALF_UP);
        } else {
            commitmentPercentage = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        Map<String, BigDecimal> expensesByCategory = new LinkedHashMap<>();
        for (TransactionCategory category : TransactionCategory.values()) {
            BigDecimal sum = safeAmount(transactionRepository.sumAmountByTypeAndCategory(TransactionType.EXPENSE, category));
            if (sum.compareTo(BigDecimal.ZERO) > 0) {
                expensesByCategory.put(category.getDisplayName(), sum);
            }
        }

        long totalCount = transactionRepository.count();
        return new BudgetSummaryResponse(
                totalIncome,
                totalExpenses,
                netBalance,
                commitmentPercentage,
                totalCount,
                expensesByCategory
        );
    }

    @Transactional(readOnly = true)
    public CategoryExpenseResponse getExpensesByCategory(TransactionCategory category) {
        if (category == null) {
            throw new IllegalArgumentException("A categoria é obrigatória.");
        }
        List<TransactionResponse> expenses = transactionRepository
                .findAllByTypeAndCategoryOrderByCreatedAtDesc(TransactionType.EXPENSE, category)
                .stream()
                .map(TransactionResponse::from)
                .toList();

        BigDecimal totalSpent = expenses.stream()
                .map(TransactionResponse::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        return new CategoryExpenseResponse(
                category,
                category.getDisplayName(),
                totalSpent,
                expenses.size(),
                expenses
        );
    }

    @Transactional(readOnly = true)
    public BudgetAlertResponse checkBudgetAlert(BigDecimal monthlyLimit) {
        if (monthlyLimit == null || monthlyLimit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O limite mensal deve ser um valor positivo maior que zero.");
        }

        BigDecimal normalizedLimit = monthlyLimit.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalExpenses = safeAmount(transactionRepository.sumAmountByType(TransactionType.EXPENSE));
        BigDecimal remaining = normalizedLimit.subtract(totalExpenses).setScale(2, RoundingMode.HALF_UP);
        BigDecimal usagePercentage = totalExpenses
                .multiply(HUNDRED)
                .divide(normalizedLimit, 2, RoundingMode.HALF_UP);

        String alertLevel;
        String message;
        List<String> recommendations = new ArrayList<>();

        if (usagePercentage.compareTo(CRITICAL_THRESHOLD) >= 0) {
            alertLevel = "EXCEEDED_100";
            BigDecimal exceededBy = totalExpenses.subtract(normalizedLimit).max(BigDecimal.ZERO);
            message = String.format(
                    "ALERTA CRÍTICO: Você atingiu %.2f%% do teto mensal de R$ %.2f (excedente de R$ %.2f).",
                    usagePercentage, normalizedLimit, exceededBy
            );
            recommendations.add("Pause imediatamente gastos não essenciais nas categorias Lazer e Outros.");
            recommendations.add("Revise assinaturas recorrentes e despesas variáveis da semana.");
            recommendations.add("Priorize apenas contas essenciais (Moradia, Alimentação básica e Saúde) até o próximo ciclo.");
        } else if (usagePercentage.compareTo(WARNING_THRESHOLD) >= 0) {
            alertLevel = "WARNING_80";
            message = String.format(
                    "ATENÇÃO: Você já consumiu %.2f%% do seu limite mensal de R$ %.2f. Restam R$ %.2f.",
                    usagePercentage, normalizedLimit, remaining
            );
            recommendations.add("Defina um teto diário para o saldo restante de R$ " + remaining + ".");
            recommendations.add("Consulte os gastos por categoria para identificar o maior vilão do mês.");
            recommendations.add("Evite compras por impulso ou parcelamentos novos neste período.");
        } else {
            alertLevel = "OK";
            message = String.format(
                    "ORÇAMENTO SAUDÁVEL: Você utilizou %.2f%% do teto mensal de R$ %.2f. Ainda há R$ %.2f disponíveis.",
                    usagePercentage, normalizedLimit, remaining
            );
            recommendations.add("Mantenha o ritmo atual de controle financeiro.");
            recommendations.add("Considere direcionar parte do saldo livre para sua reserva de emergência.");
        }

        return new BudgetAlertResponse(
                normalizedLimit,
                totalExpenses,
                remaining,
                usagePercentage,
                alertLevel,
                message,
                recommendations
        );
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O valor da transação deve ser positivo e maior que zero.");
        }
    }

    private BigDecimal safeAmount(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : amount.setScale(2, RoundingMode.HALF_UP);
    }
}
