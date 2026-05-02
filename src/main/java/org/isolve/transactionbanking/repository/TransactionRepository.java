package org.isolve.transactionbanking.repository;

import org.isolve.transactionbanking.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    
    List<Transaction> findByAccountNumberOrderByTransactionDateDesc(String accountNumber);

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0)
            FROM Transaction t
            WHERE t.accountNumber = :accountNumber
            AND t.transactionType = 'Debit'
            AND t.transactionDate >= :startOfDay
            AND t.transactionDate < :endOfDay
            """)
    BigDecimal getDailyDebitTotal(
            @Param("accountNumber") String accountNumber,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay
    );

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.accountNumber = :accountNumber")
    long countByAccountNumber(@Param("accountNumber") String accountNumber);
}
