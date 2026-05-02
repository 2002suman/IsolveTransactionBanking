package org.isolve.transactionbanking.service;

import lombok.extern.slf4j.Slf4j;
import org.isolve.transactionbanking.dto.TransactionRequest;
import org.isolve.transactionbanking.dto.TransactionResponse;
import org.isolve.transactionbanking.entity.Customer;
import org.isolve.transactionbanking.entity.Transaction;
import org.isolve.transactionbanking.entity.TransactionLog;
import org.isolve.transactionbanking.repository.CustomerRepository;
import org.isolve.transactionbanking.repository.TransactionLogRepository;
import org.isolve.transactionbanking.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class TransactionService {
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private TransactionLogRepository transactionLogRepository;

    /**
     * Process transaction with all validations in Java
     */
    @Transactional
    public Map<String, Object> processTransaction(TransactionRequest request) {
        log.info("Processing transaction - Account: {}, Amount: {}, Type: {}", 
                request.getAccountNumber(), request.getAmount(), request.getTransactionType());
        
        Map<String, Object> result = new HashMap<>();

        try {
            // Validate input
            if (request.getAccountNumber() == null || request.getAccountNumber().trim().isEmpty()) {
                result.put("status", "Failed");
                result.put("message", "Account number is required");
                logTransaction(request.getAccountNumber(), "Failed", "Account number is required");
                return result;
            }
            if (request.getAmount() == null || request.getAmount().signum() <= 0) {
                result.put("status", "Failed");
                result.put("message", "Amount must be positive");
                logTransaction(request.getAccountNumber(), "Failed", "Amount must be positive");
                return result;
            }
            if (request.getTransactionType() == null || request.getTransactionType().trim().isEmpty()) {
                result.put("status", "Failed");
                result.put("message", "Transaction type is required (Credit/Debit)");
                logTransaction(request.getAccountNumber(), "Failed", "Transaction type is required (Credit/Debit)");
                return result;
            }
            if (!request.getTransactionType().equalsIgnoreCase("Credit") &&
                !request.getTransactionType().equalsIgnoreCase("Debit")) {
                result.put("status", "Failed");
                result.put("message", "Transaction type must be 'Credit' or 'Debit'");
                logTransaction(request.getAccountNumber(), "Failed", "Transaction type must be 'Credit' or 'Debit'");
                return result;
            }

            // Validate account existence and get customer details
            Customer customer = customerRepository.findByAccountNumber(request.getAccountNumber())
                    .orElse(null);

            if (customer == null) {
                result.put("status", "Failed");
                result.put("message", "Account does not exist");
                logTransaction(request.getAccountNumber(), "Failed", "Account does not exist");
                return result;
            }

            // Validate KYC status for high-value credits
            if (customer.getKycStatus().equals("Pending") && request.getAmount().compareTo(BigDecimal.valueOf(50000)) > 0) {
                result.put("status", "Failed");
                result.put("message", "KYC verification required for transactions above 50,000");
                logTransaction(request.getAccountNumber(), "Failed", "KYC verification required for transactions above 50,000");
                return result;
            }

            // Validate balance for debit transactions
            if (request.getTransactionType().equalsIgnoreCase("Debit") &&
                customer.getBalance().compareTo(request.getAmount()) < 0) {
                result.put("status", "Failed");
                result.put("message", "Insufficient balance for this transaction");
                logTransaction(request.getAccountNumber(), "Failed", "Insufficient balance for this transaction");
                return result;
            }

            // Check daily debit limit
            if (request.getTransactionType().equalsIgnoreCase("Debit")) {
                LocalDate today = LocalDate.now();
                LocalDateTime startOfDay = today.atStartOfDay();
                LocalDateTime endOfDay = startOfDay.plusDays(1);
                BigDecimal dailyDebitTotal = transactionRepository.getDailyDebitTotal(
                        request.getAccountNumber(),
                        startOfDay,
                        endOfDay
                );

                if (dailyDebitTotal.add(request.getAmount()).compareTo(BigDecimal.valueOf(100000)) > 0) {
                    result.put("status", "Failed");
                    result.put("message", "Daily debit limit exceeded (100,000)");
                    logTransaction(request.getAccountNumber(), "Failed", "Daily debit limit exceeded (100,000)");
                    return result;
                }
            }

            // Process transaction successfully
            // Update balance
            if (request.getTransactionType().equalsIgnoreCase("Credit")) {
                customer.setBalance(customer.getBalance().add(request.getAmount()));
            } else { // Debit
                customer.setBalance(customer.getBalance().subtract(request.getAmount()));
            }
            customerRepository.save(customer);

            // Insert into transactions table
            Transaction transaction = new Transaction();
            transaction.setAccountNumber(request.getAccountNumber());
            transaction.setAmount(request.getAmount());
            transaction.setTransactionType(request.getTransactionType());
            transaction.setStatus("Completed");
            transactionRepository.save(transaction);

            // Log successful transaction
            result.put("status", "Success");
            result.put("message", "Transaction processed successfully");
            result.put("transactionId", transaction.getTransactionId());

            logTransaction(request.getAccountNumber(), "Success", "Transaction processed successfully");

        } catch (Exception e) {
            log.error("Error processing transaction: ", e);
            result.put("status", "Failed");
            result.put("message", "Error processing transaction: " + e.getMessage());
            logTransaction(request.getAccountNumber(), "Failed", "Error processing transaction: " + e.getMessage());
        }

        return result;
    }
    
    /**
     * Get transactions by account number
     */
    public List<TransactionResponse> getTransactionsByAccountNumber(String accountNumber) {
        log.info("Fetching transactions for account: {}", accountNumber);
        
        List<Transaction> transactions = transactionRepository.findByAccountNumberOrderByTransactionDateDesc(accountNumber);
        
        if (transactions.isEmpty()) {
            log.warn("No transactions found for account: {}", accountNumber);
        }
        
        return transactions.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }
    
    /**
     * Get transaction by ID
     */
    public TransactionResponse getTransactionById(Long transactionId) {
        log.info("Fetching transaction with ID: {}", transactionId);
        
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found with ID: " + transactionId));
        
        return convertToResponse(transaction);
    }
    
    /**
     * Get all transactions
     */
    public List<TransactionResponse> getAllTransactions() {
        log.info("Fetching all transactions");
        
        return transactionRepository.findAll().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }
    
    /**
     * Helper method to convert Transaction entity to TransactionResponse DTO
     */
    private TransactionResponse convertToResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getTransactionId(),
                transaction.getAccountNumber(),
                transaction.getAmount(),
                transaction.getTransactionType(),
                transaction.getTransactionDate(),
                transaction.getStatus()
        );
    }

    /**
     * Helper method to log transactions
     */
    private void logTransaction(String accountNumber, String status, String remarks) {
        try {
            TransactionLog log = new TransactionLog();
            log.setAccountNumber(accountNumber);
            log.setStatus(status);
            log.setRemarks(remarks);
            transactionLogRepository.save(log);
        } catch (Exception e) {
            log.error("Error logging transaction: ", e);
        }
    }
}
