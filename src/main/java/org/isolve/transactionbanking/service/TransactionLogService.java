package org.isolve.transactionbanking.service;

import lombok.extern.slf4j.Slf4j;
import org.isolve.transactionbanking.entity.TransactionLog;
import org.isolve.transactionbanking.repository.TransactionLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class TransactionLogService {

    @Autowired
    private TransactionLogRepository transactionLogRepository;

    /**
     * Get transaction logs by account number
     */
    public List<TransactionLog> getLogsByAccountNumber(String accountNumber) {
        log.info("Fetching transaction logs for account: {}", accountNumber);

        List<TransactionLog> logs = transactionLogRepository.findByAccountNumberOrderByCreatedDateDesc(accountNumber);

        if (logs.isEmpty()) {
            log.warn("No transaction logs found for account: {}", accountNumber);
        }

        return logs;
    }

    /**
     * Get transaction logs by status
     */
    public List<TransactionLog> getLogsByStatus(String status) {
        log.info("Fetching transaction logs with status: {}", status);

        if (!status.equals("Success") && !status.equals("Failed")) {
            throw new IllegalArgumentException("Status must be 'Success' or 'Failed'");
        }

        return transactionLogRepository.findByStatus(status);
    }

    /**
     * Get all transaction logs
     */
    public List<TransactionLog> getAllLogs() {
        log.info("Fetching all transaction logs");
        return transactionLogRepository.findAll();
    }
}

