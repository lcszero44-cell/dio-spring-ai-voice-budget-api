package com.dio.voicebudget.ai;

import com.dio.voicebudget.domain.TransactionCategory;
import com.dio.voicebudget.domain.TransactionType;
import com.dio.voicebudget.dto.BudgetAlertResponse;
import com.dio.voicebudget.dto.BudgetSummaryResponse;
import com.dio.voicebudget.dto.CategoryExpenseResponse;
import com.dio.voicebudget.dto.TransactionResponse;
import com.dio.voicebudget.service.AuditService;
import com.dio.voicebudget.service.TransactionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinancialToolsTest {

    @Mock
    private TransactionService transactionService;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private FinancialTools financialTools;

    @Test
    @DisplayName("Tool registrarTransacao deve persistir transação e registrar auditoria")
    void shouldRegisterTransactionAndRecordAuditLog() {
        TransactionResponse expected = new TransactionResponse(
                1L, "Corrida de Uber", new BigDecimal("34.90"),
                TransactionType.EXPENSE, TransactionCategory.TRANSPORTE, "Transporte", LocalDateTime.now()
        );
        when(transactionService.createFromTool("Corrida de Uber", new BigDecimal("34.90"), "EXPENSE", "TRANSPORTE"))
                .thenReturn(expected);

        TransactionResponse result = financialTools.registrarTransacao(
                "Corrida de Uber", new BigDecimal("34.90"), "EXPENSE", "TRANSPORTE"
        );

        assertThat(result).isEqualTo(expected);
        verify(auditService).record(
                eq("TOOL_CALL"),
                eq("Corrida de Uber"),
                eq("registrarTransacao"),
                anyString(),
                anyString(),
                eq("SUCCESS")
        );
    }

    @Test
    @DisplayName("Tool registrarTransacao deve registrar auditoria de erro ao receber valor inválido")
    void shouldAuditErrorWhenRegisterTransactionFails() {
        when(transactionService.createFromTool("Erro", new BigDecimal("-50.00"), "EXPENSE", "OUTROS"))
                .thenThrow(new IllegalArgumentException("O valor da transação deve ser positivo e maior que zero."));

        assertThatThrownBy(() -> financialTools.registrarTransacao(
                "Erro", new BigDecimal("-50.00"), "EXPENSE", "OUTROS"
        )).isInstanceOf(IllegalArgumentException.class);

        verify(auditService).record(
                eq("TOOL_CALL"),
                eq("Erro"),
                eq("registrarTransacao"),
                anyString(),
                anyString(),
                eq("ERROR")
        );
    }

    @Test
    @DisplayName("Tool consultarSaldoEResumo deve retornar resumo consolidado e auditar chamada")
    void shouldConsultSummaryAndAudit() {
        BudgetSummaryResponse summary = new BudgetSummaryResponse(
                new BigDecimal("4000.00"),
                new BigDecimal("1500.00"),
                new BigDecimal("2500.00"),
                new BigDecimal("37.50"),
                3L,
                Map.of("Alimentação", new BigDecimal("1500.00"))
        );
        when(transactionService.getSummary()).thenReturn(summary);

        BudgetSummaryResponse result = financialTools.consultarSaldoEResumo();

        assertThat(result.netBalance()).isEqualByComparingTo("2500.00");
        verify(auditService).record(
                eq("TOOL_CALL"),
                anyString(),
                eq("consultarSaldoEResumo"),
                eq("{}"),
                anyString(),
                eq("SUCCESS")
        );
    }

    @Test
    @DisplayName("Tool consultarGastosPorCategoria deve resolver categoria em português natural")
    void shouldResolveNaturalLanguageCategory() {
        CategoryExpenseResponse expected = new CategoryExpenseResponse(
                TransactionCategory.ALIMENTACAO, "Alimentação", new BigDecimal("420.00"), 3, List.of()
        );
        when(transactionService.getExpensesByCategory(TransactionCategory.ALIMENTACAO)).thenReturn(expected);

        CategoryExpenseResponse result = financialTools.consultarGastosPorCategoria("alimentação");

        assertThat(result.category()).isEqualTo(TransactionCategory.ALIMENTACAO);
        assertThat(result.totalSpent()).isEqualByComparingTo("420.00");
        verify(auditService).record(
                eq("TOOL_CALL"),
                anyString(),
                eq("consultarGastosPorCategoria"),
                eq("categoria=ALIMENTACAO"),
                anyString(),
                eq("SUCCESS")
        );
    }

    @Test
    @DisplayName("Tool verificarAlertaOrcamento deve retornar alerta e auditar chamada")
    void shouldCheckBudgetAlertAndAudit() {
        BudgetAlertResponse alert = new BudgetAlertResponse(
                new BigDecimal("2000.00"),
                new BigDecimal("1650.00"),
                new BigDecimal("350.00"),
                new BigDecimal("82.50"),
                "WARNING_80",
                "ATENÇÃO",
                List.of("Controle seus gastos")
        );
        when(transactionService.checkBudgetAlert(new BigDecimal("2000.00"))).thenReturn(alert);

        BudgetAlertResponse result = financialTools.verificarAlertaOrcamento(new BigDecimal("2000.00"));

        assertThat(result.alertLevel()).isEqualTo("WARNING_80");
        verify(auditService).record(
                eq("TOOL_CALL"),
                anyString(),
                eq("verificarAlertaOrcamento"),
                eq("limiteMensal=2000.00"),
                anyString(),
                eq("SUCCESS")
        );
    }
}
