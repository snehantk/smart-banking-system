package com.smartbanking.repository;

import com.smartbanking.entity.Transaction;
import com.smartbanking.entity.TransactionType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    @Query("SELECT DISTINCT t FROM Transaction t " +
           "LEFT JOIN FETCH t.senderAccount sa " +
           "LEFT JOIN FETCH sa.user " +
           "LEFT JOIN FETCH t.receiverAccount ra " +
           "LEFT JOIN FETCH ra.user " +
           "WHERE (sa IS NOT NULL AND sa.user.id = :userId) " +
           "   OR (ra IS NOT NULL AND ra.user.id = :userId) " +
           "ORDER BY t.transactionDate DESC, t.id DESC")
    List<Transaction> findAllForUser(@Param("userId") Long userId);

    @Query("SELECT t FROM Transaction t " +
           "LEFT JOIN FETCH t.senderAccount sa " +
           "LEFT JOIN FETCH sa.user " +
           "LEFT JOIN FETCH t.receiverAccount ra " +
           "LEFT JOIN FETCH ra.user " +
           "WHERE (sa IS NOT NULL AND sa.user.id = :userId) " +
           "   OR (ra IS NOT NULL AND ra.user.id = :userId) " +
           "ORDER BY t.transactionDate DESC, t.id DESC")
    List<Transaction> findRecentForUser(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT DISTINCT t FROM Transaction t " +
           "LEFT JOIN FETCH t.senderAccount sa " +
           "LEFT JOIN FETCH sa.user " +
           "LEFT JOIN FETCH t.receiverAccount ra " +
           "LEFT JOIN FETCH ra.user " +
           "ORDER BY t.transactionDate DESC, t.id DESC")
    List<Transaction> findAllWithAccountsOrderByDateDesc();

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.transactionType = :type AND t.status = 'SUCCESS'")
    BigDecimal sumAmountByType(@Param("type") TransactionType type);

    long countByTransactionType(TransactionType type);

    @Query("SELECT t.transactionType, COUNT(t), COALESCE(SUM(CASE WHEN t.status = 'SUCCESS' THEN t.amount ELSE 0 END), 0) " +
           "FROM Transaction t GROUP BY t.transactionType")
    List<Object[]> summarizeByTransactionType();
}
