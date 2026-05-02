package org.isolve.transactionbanking.service;

import lombok.extern.slf4j.Slf4j;
import org.isolve.transactionbanking.dto.CreateCustomerRequest;
import org.isolve.transactionbanking.dto.CustomerResponse;
import org.isolve.transactionbanking.dto.UpdateCustomerRequest;
import org.isolve.transactionbanking.entity.Customer;
import org.isolve.transactionbanking.entity.TransactionLog;
import org.isolve.transactionbanking.repository.CustomerRepository;
import org.isolve.transactionbanking.repository.TransactionLogRepository;
import org.isolve.transactionbanking.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CustomerService {
    
    @Autowired
    private CustomerRepository customerRepository;
    
    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private TransactionLogRepository transactionLogRepository;

    /**
     * Get all customers
     */
    public List<CustomerResponse> getAllCustomers() {
        log.info("Fetching all customers");
        return customerRepository.findAll().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }
    
    /**
     * Get customer by account number
     */
    public CustomerResponse getCustomerByAccountNumber(String accountNumber) {
        log.info("Fetching customer by account number: {}", accountNumber);
        Customer customer = customerRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new RuntimeException("Customer not found with account number: " + accountNumber));
        return convertToResponse(customer);
    }
    
    /**
     * Create new customer with business logic
     */
    @Transactional
    public Map<String, Object> createCustomer(CreateCustomerRequest request) {
        log.info("Creating customer with account number: {}", request.getAccountNumber());
        
        Map<String, Object> result = new HashMap<>();

        try {
            // Validate input
            if (request.getCustomerName() == null || request.getCustomerName().trim().isEmpty()) {
                result.put("status", "Failed");
                result.put("message", "Customer name is required");
                logTransaction(request.getAccountNumber(), "Failed", "Customer name is required");
                return result;
            }
            if (request.getAccountNumber() == null || request.getAccountNumber().trim().isEmpty()) {
                result.put("status", "Failed");
                result.put("message", "Account number is required");
                logTransaction(request.getAccountNumber(), "Failed", "Account number is required");
                return result;
            }
            if (request.getBalance() != null && request.getBalance().compareTo(BigDecimal.ZERO) < 0) {
                result.put("status", "Failed");
                result.put("message", "Balance must be zero or positive");
                logTransaction(request.getAccountNumber(), "Failed", "Balance must be zero or positive");
                return result;
            }
            if (request.getKycStatus() != null
                    && !request.getKycStatus().trim().isEmpty()
                    && !request.getKycStatus().equals("Verified")
                    && !request.getKycStatus().equals("Pending")) {
                result.put("status", "Failed");
                result.put("message", "Invalid KYC status. Must be Verified or Pending");
                logTransaction(request.getAccountNumber(), "Failed", "Invalid KYC status. Must be Verified or Pending");
                return result;
            }

            // Check if account number already exists
            if (customerRepository.existsByAccountNumber(request.getAccountNumber())) {
                result.put("status", "Failed");
                result.put("message", "Account number already exists");
                logTransaction(request.getAccountNumber(), "Failed", "Account number already exists");
                return result;
            }

            // Create new customer
            Customer customer = new Customer();
            customer.setCustomerName(request.getCustomerName().trim());
            customer.setAccountNumber(request.getAccountNumber().trim());
            customer.setBalance(request.getBalance() != null ? request.getBalance() : BigDecimal.ZERO);
            customer.setKycStatus(
                    request.getKycStatus() != null && !request.getKycStatus().trim().isEmpty()
                            ? request.getKycStatus().trim()
                            : "Pending"
            );

            Customer savedCustomer = customerRepository.save(customer);

            result.put("status", "Success");
            result.put("message", "Customer created successfully");
            result.put("customerId", savedCustomer.getCustomerId());

            logTransaction(request.getAccountNumber(), "Success", "Customer created successfully");

        } catch (Exception e) {
            log.error("Error creating customer: ", e);
            result.put("status", "Failed");
            result.put("message", "Error creating customer: " + e.getMessage());
            logTransaction(request.getAccountNumber(), "Failed", "Error creating customer: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * Update customer with business logic
     */
    @Transactional
    public Map<String, Object> updateCustomer(String accountNumber, UpdateCustomerRequest request) {
        log.info("Updating customer with account number: {}", accountNumber);
        
        Map<String, Object> result = new HashMap<>();

        try {
            // Check if customer exists
            Customer customer = customerRepository.findByAccountNumber(accountNumber)
                    .orElseThrow(() -> new RuntimeException("Customer not found with account number: " + accountNumber));

            // Validate KYC status if provided
            if (request.getKycStatus() != null && !request.getKycStatus().isEmpty()) {
                if (!request.getKycStatus().equals("Verified") && !request.getKycStatus().equals("Pending")) {
                    result.put("status", "Failed");
                    result.put("message", "Invalid KYC status. Must be Verified or Pending");
                    logTransaction(accountNumber, "Failed", "Invalid KYC status. Must be Verified or Pending");
                    return result;
                }
                customer.setKycStatus(request.getKycStatus());
            }

            // Update customer name if provided
            if (request.getCustomerName() != null && !request.getCustomerName().trim().isEmpty()) {
                customer.setCustomerName(request.getCustomerName());
            }

            customerRepository.save(customer);

            result.put("status", "Success");
            result.put("message", "Customer updated successfully");

            logTransaction(accountNumber, "Success", "Customer updated successfully");

        } catch (RuntimeException e) {
            log.warn("Customer not found: {}", accountNumber);
            result.put("status", "Failed");
            result.put("message", e.getMessage());
            logTransaction(accountNumber, "Failed", e.getMessage());
        } catch (Exception e) {
            log.error("Error updating customer: ", e);
            result.put("status", "Failed");
            result.put("message", "Error updating customer: " + e.getMessage());
            logTransaction(accountNumber, "Failed", "Error updating customer: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * Delete customer with business logic
     */
    @Transactional
    public Map<String, Object> deleteCustomer(String accountNumber) {
        log.info("Deleting customer with account number: {}", accountNumber);
        
        Map<String, Object> result = new HashMap<>();

        try {
            // Check if customer exists
            Customer customer = customerRepository.findByAccountNumber(accountNumber)
                    .orElseThrow(() -> new RuntimeException("Customer not found with account number: " + accountNumber));

            // Check if there are any transactions (restrict deletion if transactions exist)
            long transactionCount = transactionRepository.countByAccountNumber(accountNumber);
            if (transactionCount > 0) {
                result.put("status", "Failed");
                result.put("message", "Cannot delete customer with existing transactions. Found " + transactionCount + " transaction(s)");
                logTransaction(accountNumber, "Failed", "Cannot delete customer with existing transactions. Found " + transactionCount + " transaction(s)");
                return result;
            }

            // Delete related logs first
            transactionLogRepository.deleteByAccountNumber(accountNumber);

            // Delete customer
            customerRepository.deleteByAccountNumber(accountNumber);

            result.put("status", "Success");
            result.put("message", "Customer deleted successfully");

            logTransaction(accountNumber, "Success", "Customer deleted successfully");

        } catch (RuntimeException e) {
            log.warn("Customer not found: {}", accountNumber);
            result.put("status", "Failed");
            result.put("message", e.getMessage());
            logTransaction(accountNumber, "Failed", e.getMessage());
        } catch (Exception e) {
            log.error("Error deleting customer: ", e);
            result.put("status", "Failed");
            result.put("message", "Error deleting customer: " + e.getMessage());
            logTransaction(accountNumber, "Failed", "Error deleting customer: " + e.getMessage());
        }

        return result;
    }
    
    /**
     * Get customer balance
     */
    public BigDecimal getCustomerBalance(String accountNumber) {
        log.info("Fetching balance for account: {}", accountNumber);
        Customer customer = customerRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new RuntimeException("Customer not found with account number: " + accountNumber));
        return customer.getBalance();
    }
    
    /**
     * Helper method to convert Customer entity to CustomerResponse DTO
     */
    private CustomerResponse convertToResponse(Customer customer) {
        return new CustomerResponse(
                customer.getCustomerId(),
                customer.getCustomerName(),
                customer.getAccountNumber(),
                customer.getBalance(),
                customer.getKycStatus(),
                customer.getCreatedDate(),
                customer.getUpdatedDate()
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
