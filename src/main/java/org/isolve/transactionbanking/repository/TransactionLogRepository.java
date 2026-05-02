package org.isolve.transactionbanking.repository;

import org.isolve.transactionbanking.entity.TransactionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransactionLogRepository extends JpaRepository<TransactionLog, Long> {

    List<TransactionLog> findByAccountNumberOrderByCreatedDateDesc(String accountNumber);

    List<TransactionLog> findByStatus(String status);

    void deleteByAccountNumber(String accountNumber);
}
