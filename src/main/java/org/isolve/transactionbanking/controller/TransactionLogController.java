package org.isolve.transactionbanking.controller;

import lombok.extern.slf4j.Slf4j;
import org.isolve.transactionbanking.dto.ApiResponse;
import org.isolve.transactionbanking.entity.TransactionLog;
import org.isolve.transactionbanking.service.TransactionLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/logs")
@CrossOrigin(origins = "*")
public class TransactionLogController {

    @Autowired
    private TransactionLogService transactionLogService;

    /**
     * Get all transaction logs
     */
    @GetMapping
    public ResponseEntity<ApiResponse> getAllLogs() {
        log.info("GET /api/logs - Fetching all transaction logs");
        try {
            List<TransactionLog> logs = transactionLogService.getAllLogs();
            return ResponseEntity.ok(new ApiResponse("Success", "Logs retrieved successfully", logs));
        } catch (Exception e) {
            log.error("Error fetching logs: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("Failed", "Error fetching logs: " + e.getMessage()));
        }
    }

    /**
     * Get logs by account number
     */
    @GetMapping("/account/{accountNumber}")
    public ResponseEntity<ApiResponse> getLogsByAccountNumber(
            @PathVariable String accountNumber) {
        log.info("GET /api/logs/account/{} - Fetching logs", accountNumber);
        try {
            List<TransactionLog> logs = transactionLogService.getLogsByAccountNumber(accountNumber);
            return ResponseEntity.ok(new ApiResponse("Success", "Logs retrieved successfully", logs));
        } catch (Exception e) {
            log.error("Error fetching logs: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("Failed", "Error fetching logs: " + e.getMessage()));
        }
    }

    /**
     * Get logs by status
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<ApiResponse> getLogsByStatus(
            @PathVariable String status) {
        log.info("GET /api/logs/status/{} - Fetching logs", status);
        try {
            List<TransactionLog> logs = transactionLogService.getLogsByStatus(status);
            return ResponseEntity.ok(new ApiResponse("Success", "Logs retrieved successfully", logs));
        } catch (IllegalArgumentException e) {
            log.warn("Invalid status: {}", status);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ApiResponse("Failed", e.getMessage()));
        } catch (Exception e) {
            log.error("Error fetching logs: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse("Failed", "Error fetching logs: " + e.getMessage()));
        }
    }
}
