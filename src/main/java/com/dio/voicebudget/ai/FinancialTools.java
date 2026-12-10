package com.dio.voicebudget.ai;

import com.dio.voicebudget.domain.TransactionCategory;
import com.dio.voicebudget.dto.BudgetAlertResponse;
import com.dio.voicebudget.dto.BudgetSummaryResponse;
import com.dio.voicebudget.dto.CategoryExpenseResponse;
import com.dio.voicebudget.dto.TransactionResponse;
import com.dio.voicebudget.service.AuditService;
import com.dio.voicebudget.service.TransactionService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class FinancialTools {

    private final TransactionService transactionService;
    private final AuditService auditService;

    public FinancialTools(TransactionService transactionService, AuditService auditService) {
        this.transactionService = transactionService;
        this.auditService = auditService;
    }

    @Tool(
            name = "registrarTransacao",
            description = "Registra uma nova transação financeira (receita INCOME ou despesa EXPENSE) com validação de valor positivo e categorização automática entre ALIMENTACAO, TRANSPORTE, MORADIA, LAZER, SAUDE ou OUTROS."
    )
    public TransactionResponse registrarTransacao(
            @ToolParam(description = "Descrição clara da transação (ex: Almoço no restaurante, Salário mensal, Corrida de Uber)") String descricao,
            @ToolParam(description = "Valor numérico positivo em reais (ex: 45.90)") BigDecimal valor,
            @ToolParam(description = "Tipo da transação: INCOME para receita ou EXPENSE para despesa") String tipo,
            @ToolParam(description = "Categoria da transação: ALIMENTACAO, TRANSPORTE, MORADIA, LAZER, SAUDE ou OUTROS", required = false) String categoria
    ) {
        String args = String.format("descricao=%s, valor=%s, tipo=%s, categoria=%s", descricao, valor, tipo, categoria);
        try {
            TransactionResponse created = transactionService.createFromTool(descricao, valor, tipo, categoria);
            auditService.record(
                    "TOOL_CALL",
                    descricao,
                    "registrarTransacao",
                    args,
                    "Transação #" + created.id() + " registrada em " + created.category().getDisplayName(),
                    "SUCCESS"
            );
            return created;
        } catch (RuntimeException ex) {
            auditService.record("TOOL_CALL", descricao, "registrarTransacao", args, ex.getMessage(), "ERROR");
            throw ex;
        }
    }

    @Tool(
            name = "consultarSaldoEResumo",
            description = "Calcula e retorna o total de receitas, total de despesas, saldo líquido atual, percentual comprometido da renda e total gasto por categoria."
    )
    public BudgetSummaryResponse consultarSaldoEResumo() {
        BudgetSummaryResponse summary = transactionService.getSummary();
        auditService.record(
                "TOOL_CALL",
                "Consulta de saldo e resumo financeiro",
                "consultarSaldoEResumo",
                "{}",
                String.format("Receitas=R$%s, Despesas=R$%s, Saldo=R$%s, Comprometimento=%s%%",
                        summary.totalIncome(), summary.totalExpenses(), summary.netBalance(), summary.incomeCommitmentPercentage()),
                "SUCCESS"
        );
        return summary;
    }

    @Tool(
            name = "consultarGastosPorCategoria",
            description = "Filtra e soma todas as despesas de uma categoria específica (ALIMENTACAO, TRANSPORTE, MORADIA, LAZER, SAUDE ou OUTROS) para responder quanto foi gasto naquela categoria."
    )
    public CategoryExpenseResponse consultarGastosPorCategoria(
            @ToolParam(description = "Nome da categoria desejada (ex: Alimentação, Transporte, Moradia, Lazer, Saúde, Outros)") String categoria
    ) {
        TransactionCategory resolved = TransactionCategory.resolve(categoria, categoria);
        CategoryExpenseResponse response = transactionService.getExpensesByCategory(resolved);
        auditService.record(
                "TOOL_CALL",
                "Consulta de gastos por categoria: " + categoria,
                "consultarGastosPorCategoria",
                "categoria=" + resolved.name(),
                String.format("Total em %s: R$%s (%d transações)",
                        response.categoryLabel(), response.totalSpent(), response.transactionCount()),
                "SUCCESS"
        );
        return response;
    }

    @Tool(
            name = "verificarAlertaOrcamento",
            description = "Analisa se o total de despesas ultrapassou 80% (alerta) ou 100% (excedido) do limite mensal informado e retorna o status e recomendações práticas."
    )
    public BudgetAlertResponse verificarAlertaOrcamento(
            @ToolParam(description = "Valor positivo do limite/teto mensal de despesas em reais (ex: 3000.00)") BigDecimal limiteMensal
    ) {
        String args = "limiteMensal=" + limiteMensal;
        try {
            BudgetAlertResponse alert = transactionService.checkBudgetAlert(limiteMensal);
            auditService.record(
                    "TOOL_CALL",
                    "Verificação de alerta de orçamento mensal",
                    "verificarAlertaOrcamento",
                    args,
                    String.format("Status=%s, Uso=%s%%", alert.alertLevel(), alert.usagePercentage()),
                    "SUCCESS"
            );
            return alert;
        } catch (RuntimeException ex) {
            auditService.record("TOOL_CALL", "Verificação de alerta de orçamento mensal", "verificarAlertaOrcamento", args, ex.getMessage(), "ERROR");
            throw ex;
        }
    }
}
