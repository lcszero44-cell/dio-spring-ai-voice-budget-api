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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private TransactionService transactionService;

    @Test
    @DisplayName("Deve criar transação com categorização automática quando categoria não é informada")
    void shouldCreateTransactionWithAutomaticCategorization() {
        CreateTransactionRequest request = new CreateTransactionRequest(
                "Almoço no restaurante central",
                new BigDecimal("48.50"),
                TransactionType.EXPENSE,
                null
        );

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        TransactionResponse response = transactionService.create(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.amount()).isEqualByComparingTo("48.50");
        assertThat(response.type()).isEqualTo(TransactionType.EXPENSE);
        assertThat(response.category()).isEqualTo(TransactionCategory.ALIMENTACAO);
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Deve rejeitar transação com valor zero ou negativo")
    void shouldRejectNonPositiveTransactionAmount() {
        CreateTransactionRequest negativeRequest = new CreateTransactionRequest(
                "Compra inválida",
                new BigDecimal("-10.00"),
                TransactionType.EXPENSE,
                TransactionCategory.OUTROS
        );

        assertThatThrownBy(() -> transactionService.create(negativeRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positivo");

        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve calcular corretamente receitas, despesas, saldo líquido e percentual comprometido")
    void shouldCalculateBudgetSummaryCorrectly() {
        when(transactionRepository.sumAmountByType(TransactionType.INCOME)).thenReturn(new BigDecimal("5000.00"));
        when(transactionRepository.sumAmountByType(TransactionType.EXPENSE)).thenReturn(new BigDecimal("2000.00"));
        when(transactionRepository.sumAmountByTypeAndCategory(TransactionType.EXPENSE, TransactionCategory.ALIMENTACAO))
                .thenReturn(new BigDecimal("800.00"));
        when(transactionRepository.sumAmountByTypeAndCategory(TransactionType.EXPENSE, TransactionCategory.MORADIA))
                .thenReturn(new BigDecimal("1200.00"));
        when(transactionRepository.sumAmountByTypeAndCategory(TransactionType.EXPENSE, TransactionCategory.TRANSPORTE))
                .thenReturn(BigDecimal.ZERO);
        when(transactionRepository.sumAmountByTypeAndCategory(TransactionType.EXPENSE, TransactionCategory.LAZER))
                .thenReturn(BigDecimal.ZERO);
        when(transactionRepository.sumAmountByTypeAndCategory(TransactionType.EXPENSE, TransactionCategory.SAUDE))
                .thenReturn(BigDecimal.ZERO);
        when(transactionRepository.sumAmountByTypeAndCategory(TransactionType.EXPENSE, TransactionCategory.OUTROS))
                .thenReturn(BigDecimal.ZERO);
        when(transactionRepository.count()).thenReturn(4L);

        BudgetSummaryResponse summary = transactionService.getSummary();

        assertThat(summary.totalIncome()).isEqualByComparingTo("5000.00");
        assertThat(summary.totalExpenses()).isEqualByComparingTo("2000.00");
        assertThat(summary.netBalance()).isEqualByComparingTo("3000.00");
        assertThat(summary.incomeCommitmentPercentage()).isEqualByComparingTo("40.00");
        assertThat(summary.totalTransactions()).isEqualTo(4L);
        assertThat(summary.expensesByCategory())
                .containsEntry("Alimentação", new BigDecimal("800.00"))
                .containsEntry("Moradia", new BigDecimal("1200.00"));
    }

    @Test
    @DisplayName("Deve consolidar gastos por categoria específica")
    void shouldReturnExpensesByCategory() {
        Transaction t1 = new Transaction("Supermercado", new BigDecimal("320.00"), TransactionType.EXPENSE, TransactionCategory.ALIMENTACAO);
        t1.setId(10L);
        Transaction t2 = new Transaction("Padaria", new BigDecimal("35.50"), TransactionType.EXPENSE, TransactionCategory.ALIMENTACAO);
        t2.setId(11L);

        when(transactionRepository.findAllByTypeAndCategoryOrderByCreatedAtDesc(
                TransactionType.EXPENSE, TransactionCategory.ALIMENTACAO
        )).thenReturn(List.of(t1, t2));

        CategoryExpenseResponse response = transactionService.getExpensesByCategory(TransactionCategory.ALIMENTACAO);

        assertThat(response.category()).isEqualTo(TransactionCategory.ALIMENTACAO);
        assertThat(response.totalSpent()).isEqualByComparingTo("355.50");
        assertThat(response.transactionCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("Deve disparar alerta WARNING_80 quando gastos atingem entre 80% e 99.99% do limite mensal")
    void shouldTriggerWarningAlertAt80Percent() {
        when(transactionRepository.sumAmountByType(TransactionType.EXPENSE)).thenReturn(new BigDecimal("1700.00"));

        BudgetAlertResponse alert = transactionService.checkBudgetAlert(new BigDecimal("2000.00"));

        assertThat(alert.alertLevel()).isEqualTo("WARNING_80");
        assertThat(alert.usagePercentage()).isEqualByComparingTo("85.00");
        assertThat(alert.remainingBudget()).isEqualByComparingTo("300.00");
        assertThat(alert.recommendations()).isNotEmpty();
    }

    @Test
    @DisplayName("Deve disparar alerta EXCEEDED_100 quando gastos ultrapassam 100% do limite mensal")
    void shouldTriggerCriticalAlertAt100Percent() {
        when(transactionRepository.sumAmountByType(TransactionType.EXPENSE)).thenReturn(new BigDecimal("2500.00"));

        BudgetAlertResponse alert = transactionService.checkBudgetAlert(new BigDecimal("2000.00"));

        assertThat(alert.alertLevel()).isEqualTo("EXCEEDED_100");
        assertThat(alert.usagePercentage()).isEqualByComparingTo("125.00");
        assertThat(alert.remainingBudget()).isEqualByComparingTo("-500.00");
        assertThat(alert.message()).contains("ALERTA CRÍTICO");
    }

    @Test
    @DisplayName("Deve rejeitar limite mensal zero ou negativo na verificação de orçamento")
    void shouldRejectInvalidMonthlyLimit() {
        assertThatThrownBy(() -> transactionService.checkBudgetAlert(BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("limite mensal");
    }
}
