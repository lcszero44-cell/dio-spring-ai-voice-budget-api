package com.dio.voicebudget.repository;

import com.dio.voicebudget.domain.Transaction;
import com.dio.voicebudget.domain.TransactionCategory;
import com.dio.voicebudget.domain.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findAllByOrderByCreatedAtDesc();

    List<Transaction> findAllByTypeOrderByCreatedAtDesc(TransactionType type);

    List<Transaction> findAllByCategoryOrderByCreatedAtDesc(TransactionCategory category);

    List<Transaction> findAllByTypeAndCategoryOrderByCreatedAtDesc(TransactionType type, TransactionCategory category);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.type = :type")
    BigDecimal sumAmountByType(@Param("type") TransactionType type);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.type = :type AND t.category = :category")
    BigDecimal sumAmountByTypeAndCategory(@Param("type") TransactionType type, @Param("category") TransactionCategory category);
}
