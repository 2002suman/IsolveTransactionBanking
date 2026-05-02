package org.isolve.transactionbanking.controller;

import lombok.extern.slf4j.Slf4j;
import org.isolve.transactionbanking.dto.ApiResponse;
import org.isolve.transactionbanking.dto.TransactionRequest;
import org.isolve.transactionbanking.dto.TransactionResponse;
import org.isolve.transactionbanking.service.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "*")
public class TransactionController {
    
    @Autowired
    private TransactionService transactionService;
    
    /**
     * Get all transactions
     */
    @GetMapping
    public ResponseEntity<ApiResponse> getAllTransactions() {
        log.info("GET /api/transactions - Fetching all transactions");
        try {
            List<TransactionResponse> transactions = transactionService.getAllTransactions();
            return ResponseEntity.ok(new ApiResponse("Success", "Transactions retrieved successfully", transactions));
        } catch (Exception e) {
            log.error("Error fetching transactions: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("Failed", "Error fetching transactions: " + e.getMessage()));
        }
    }
    
    /**
     * Get transactions by account number
     */
    @GetMapping("/account/{accountNumber}")
    public ResponseEntity<ApiResponse> getTransactionsByAccountNumber(
            @PathVariable String accountNumber) {
        log.info("GET /api/transactions/account/{} - Fetching transactions", accountNumber);
        try {
            List<TransactionResponse> transactions = transactionService.getTransactionsByAccountNumber(accountNumber);
            return ResponseEntity.ok(new ApiResponse("Success", "Transactions retrieved successfully", transactions));
        } catch (Exception e) {
            log.error("Error fetching transactions: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("Failed", "Error fetching transactions: " + e.getMessage()));
        }
    }
    
    /**
     * Get transaction by ID
     */
    @GetMapping("/{transactionId}")
    public ResponseEntity<ApiResponse> getTransactionById(
            @PathVariable Long transactionId) {
        log.info("GET /api/transactions/{} - Fetching transaction", transactionId);
        try {
            TransactionResponse transaction = transactionService.getTransactionById(transactionId);
            return ResponseEntity.ok(new ApiResponse("Success", "Transaction retrieved successfully", transaction));
        } catch (RuntimeException e) {
            log.warn("Transaction not found: {}", transactionId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse("Failed", e.getMessage()));
        } catch (Exception e) {
            log.error("Error fetching transaction: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("Failed", "Error fetching transaction: " + e.getMessage()));
        }
    }
    
    /**
     * Process transaction with all validations
     */
    @PostMapping("/process")
    public ResponseEntity<ApiResponse> processTransaction(
            @Valid @RequestBody TransactionRequest request, BindingResult bindingResult) {
        log.info("POST /api/transactions/process - Processing transaction");
        
        if (bindingResult.hasErrors()) {
            String errorMsg = bindingResult.getAllErrors().stream()
                    .map(error -> error.getDefaultMessage())
                    .collect(Collectors.joining(", "));
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ApiResponse("Failed", "Validation error: " + errorMsg));
        }
        
        try {
            Map<String, Object> result = transactionService.processTransaction(request);
            String status = (String) result.get("status");
            String message = (String) result.get("message");
            
            if ("Success".equals(status)) {
                return ResponseEntity.ok(new ApiResponse("Success", message, result));
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(new ApiResponse("Failed", message));
            }
        } catch (IllegalArgumentException e) {
            log.warn("Validation error: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ApiResponse("Failed", "Validation error: " + e.getMessage()));
        } catch (Exception e) {
            log.error("Error processing transaction: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("Failed", "Error processing transaction: " + e.getMessage()));
        }
    }
}
