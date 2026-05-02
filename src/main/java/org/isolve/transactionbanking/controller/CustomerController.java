package org.isolve.transactionbanking.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.isolve.transactionbanking.dto.CreateCustomerRequest;
import org.isolve.transactionbanking.dto.CustomerResponse;
import org.isolve.transactionbanking.dto.UpdateCustomerRequest;
import org.isolve.transactionbanking.service.CustomerService;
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
@RequestMapping("/api/customers")
@CrossOrigin(origins = "*")
@Tag(name = "Customers", description = "Operations for managing customer records and account profiles")
public class CustomerController {
    
    @Autowired
    private CustomerService customerService;
    
    /**
     * Get all customers
     */
    @GetMapping
    @Operation(summary = "Get all customers", description = "Returns the complete list of registered customers.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customers retrieved successfully"),
            @ApiResponse(responseCode = "500", description = "Unexpected error while fetching customers")
    })
    public ResponseEntity<org.isolve.transactionbanking.dto.ApiResponse> getAllCustomers() {
        log.info("GET /api/customers - Fetching all customers");
        try {
            List<CustomerResponse> customers = customerService.getAllCustomers();
            return ResponseEntity.ok(new org.isolve.transactionbanking.dto.ApiResponse("Success", "Customers retrieved successfully", customers));
        } catch (Exception e) {
            log.error("Error fetching customers: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", "Error fetching customers: " + e.getMessage()));
        }
    }
    
    /**
     * Get customer by account number
     */
    @GetMapping("/{accountNumber}")
    @Operation(summary = "Get customer by account number", description = "Returns a single customer using the account number as the lookup key.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Customer was not found"),
            @ApiResponse(responseCode = "500", description = "Unexpected error while fetching the customer")
    })
    public ResponseEntity<org.isolve.transactionbanking.dto.ApiResponse> getCustomerByAccountNumber(
            @Parameter(description = "Customer account number", example = "ACC1001")
            @PathVariable String accountNumber) {
        log.info("GET /api/customers/{} - Fetching customer", accountNumber);
        try {
            CustomerResponse customer = customerService.getCustomerByAccountNumber(accountNumber);
            return ResponseEntity.ok(new org.isolve.transactionbanking.dto.ApiResponse("Success", "Customer retrieved successfully", customer));
        } catch (RuntimeException e) {
            log.warn("Customer not found: {}", accountNumber);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", e.getMessage()));
        } catch (Exception e) {
            log.error("Error fetching customer: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", "Error fetching customer: " + e.getMessage()));
        }
    }
    
    /**
     * Create new customer
     */
    @PostMapping
    @Operation(
            summary = "Create customer",
            description = "Creates a new customer record and account if the account number is not already in use."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Customer created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload or business validation failure"),
            @ApiResponse(responseCode = "500", description = "Unexpected error while creating the customer")
    })
    public ResponseEntity<org.isolve.transactionbanking.dto.ApiResponse> createCustomer(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Customer creation payload",
                    required = true
            )
            @Valid @RequestBody CreateCustomerRequest request, BindingResult bindingResult) {
        log.info("POST /api/customers - Creating new customer");
        
        if (bindingResult.hasErrors()) {
            String errorMsg = bindingResult.getAllErrors().stream()
                    .map(error -> error.getDefaultMessage())
                    .collect(Collectors.joining(", "));
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", "Validation error: " + errorMsg));
        }
        
        try {
            Map<String, Object> result = customerService.createCustomer(request);
            String status = (String) result.get("status");
            
            if ("Success".equals(status)) {
                return ResponseEntity.status(HttpStatus.CREATED)
                        .body(new org.isolve.transactionbanking.dto.ApiResponse("Success", (String) result.get("message"), result));
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", (String) result.get("message")));
            }
        } catch (IllegalArgumentException e) {
            log.warn("Validation error: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", "Validation error: " + e.getMessage()));
        } catch (Exception e) {
            log.error("Error creating customer: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", "Error creating customer: " + e.getMessage()));
        }
    }
    
    /**
     * Update customer
     */
    @PutMapping("/{accountNumber}")
    @Operation(summary = "Update customer", description = "Updates editable customer details such as name or KYC status.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload or business validation failure"),
            @ApiResponse(responseCode = "404", description = "Customer was not found"),
            @ApiResponse(responseCode = "500", description = "Unexpected error while updating the customer")
    })
    public ResponseEntity<org.isolve.transactionbanking.dto.ApiResponse> updateCustomer(
            @Parameter(description = "Customer account number", example = "ACC1001")
            @PathVariable String accountNumber,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Customer update payload",
                    required = true,
                    content = @Content(examples = @ExampleObject(value = """
                            {
                              "customerName": "Ravi K. Sharma",
                              "kycStatus": "VERIFIED"
                            }
                            """))
            )
            @RequestBody UpdateCustomerRequest request) {
        log.info("PUT /api/customers/{} - Updating customer", accountNumber);
        try {
            Map<String, Object> result = customerService.updateCustomer(accountNumber, request);
            String status = (String) result.get("status");
            
            if ("Success".equals(status)) {
                return ResponseEntity.ok(new org.isolve.transactionbanking.dto.ApiResponse("Success", (String) result.get("message")));
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", (String) result.get("message")));
            }
        } catch (IllegalArgumentException e) {
            log.warn("Validation error: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", "Validation error: " + e.getMessage()));
        } catch (RuntimeException e) {
            log.warn("Customer not found: {}", accountNumber);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", e.getMessage()));
        } catch (Exception e) {
            log.error("Error updating customer: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", "Error updating customer: " + e.getMessage()));
        }
    }
    
    /**
     * Delete customer
     */
    @DeleteMapping("/{accountNumber}")
    @Operation(summary = "Delete customer", description = "Deletes a customer record using the account number.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Customer was not found"),
            @ApiResponse(responseCode = "500", description = "Unexpected error while deleting the customer")
    })
    public ResponseEntity<org.isolve.transactionbanking.dto.ApiResponse> deleteCustomer(
            @Parameter(description = "Customer account number", example = "ACC1001")
            @PathVariable String accountNumber) {
        log.info("DELETE /api/customers/{} - Deleting customer", accountNumber);
        try {
            Map<String, Object> result = customerService.deleteCustomer(accountNumber);
            String status = (String) result.get("status");
            
            if ("Success".equals(status)) {
                return ResponseEntity.ok(new org.isolve.transactionbanking.dto.ApiResponse("Success", (String) result.get("message")));
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", (String) result.get("message")));
            }
        } catch (RuntimeException e) {
            log.warn("Customer not found: {}", accountNumber);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", e.getMessage()));
        } catch (Exception e) {
            log.error("Error deleting customer: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new org.isolve.transactionbanking.dto.ApiResponse("Failed", "Error deleting customer: " + e.getMessage()));
        }
    }
}
