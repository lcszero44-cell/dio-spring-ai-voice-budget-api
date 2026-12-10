package com.dio.voicebudget.controller;

import com.dio.voicebudget.domain.TransactionCategory;
import com.dio.voicebudget.domain.TransactionType;
import com.dio.voicebudget.dto.BudgetAlertResponse;
import com.dio.voicebudget.dto.BudgetSummaryResponse;
import com.dio.voicebudget.dto.CategoryExpenseResponse;
import com.dio.voicebudget.dto.CreateTransactionRequest;
import com.dio.voicebudget.dto.TransactionResponse;
import com.dio.voicebudget.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
@Tag(name = "Transações & Analytics", description = "CRUD REST, filtros por tipo/categoria, resumo consolidado e alerta de orçamento")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping
    @Operation(summary = "Listar transações com filtros opcionais por tipo (INCOME/EXPENSE) e categoria")
    public ResponseEntity<List<TransactionResponse>> list(
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) TransactionCategory category
    ) {
        return ResponseEntity.ok(transactionService.list(type, category));
    }

    @PostMapping
    @Operation(summary = "Registrar uma nova transação financeira manualmente")
    public ResponseEntity<TransactionResponse> create(@Valid @RequestBody CreateTransactionRequest request) {
        TransactionResponse created = transactionService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/summary")
    @Operation(summary = "Obter balanço consolidado (receitas, despesas, saldo líquido e % comprometido da renda)")
    public ResponseEntity<BudgetSummaryResponse> summary() {
        return ResponseEntity.ok(transactionService.getSummary());
    }

    @GetMapping("/categories/{category}")
    @Operation(summary = "Consultar despesas consolidadas de uma categoria específica")
    public ResponseEntity<CategoryExpenseResponse> byCategory(@PathVariable TransactionCategory category) {
        return ResponseEntity.ok(transactionService.getExpensesByCategory(category));
    }

    @GetMapping("/budget-alert")
    @Operation(summary = "Verificar alerta de orçamento mensal (faixas de 80% e 100%) com recomendações práticas")
    public ResponseEntity<BudgetAlertResponse> budgetAlert(@RequestParam BigDecimal monthlyLimit) {
        return ResponseEntity.ok(transactionService.checkBudgetAlert(monthlyLimit));
    }
}
