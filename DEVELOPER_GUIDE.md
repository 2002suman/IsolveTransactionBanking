# Developer Quick Reference Guide

## Overview

This document provides developers with quick reference information about the Transaction Banking System codebase.

## Directory Structure

```
org/isolve/transactionbanking/
├── controller/              REST API endpoints
│   ├── CustomerController
│   ├── TransactionController
│   └── TransactionLogController
├── service/                 Business logic layer
│   ├── CustomerService
│   ├── TransactionService
│   └── TransactionLogService
├── repository/              Data access layer
│   ├── CustomerRepository (JPA)
│   ├── TransactionRepository (JPA)
│   ├── TransactionLogRepository (JPA)
│   └── StoredProcedureExecutor
├── entity/                  JPA entities
│   ├── Customer
│   ├── Transaction
│   └── TransactionLog
├── dto/                     Data transfer objects
│   ├── ApiResponse
│   ├── CreateCustomerRequest
│   ├── UpdateCustomerRequest
│   ├── TransactionRequest
│   ├── TransactionResponse
│   └── CustomerResponse
├── exception/               Exception handling
│   └── GlobalExceptionHandler
└── TransactionbankingApplication    Main class
```

## Component Responsibilities

### Controllers
**Purpose**: Handle HTTP requests and responses

```
CustomerController
├── GET  /api/customers              → getAllCustomers()
├── GET  /api/customers/{id}         → getCustomerByAccountNumber()
├── POST /api/customers              → createCustomer()
├── PUT  /api/customers/{id}         → updateCustomer()
└── DELETE /api/customers/{id}       → deleteCustomer()

TransactionController
├── GET  /api/transactions                           → getAllTransactions()
├── GET  /api/transactions/{id}                      → getTransactionById()
├── GET  /api/transactions/account/{accountNumber}   → getTransactionsByAccount()
└── POST /api/transactions/process                   → processTransaction()

TransactionLogController
├── GET /api/logs                                   → getAllLogs()
├── GET /api/logs/account/{accountNumber}          → getLogsByAccountNumber()
└── GET /api/logs/status/{status}                  → getLogsByStatus()
```

### Services
**Purpose**: Implement business logic and validations

```
CustomerService
├── getAllCustomers()
├── getCustomerByAccountNumber()
├── createCustomer()              [calls StoredProcedureExecutor]
├── updateCustomer()              [calls StoredProcedureExecutor]
├── deleteCustomer()              [calls StoredProcedureExecutor]
└── getCustomerBalance()

TransactionService
├── getAllTransactions()
├── getTransactionById()
├── getTransactionsByAccountNumber()
└── processTransaction()          [calls StoredProcedureExecutor]

TransactionLogService
├── getAllLogs()
├── getLogsByAccountNumber()
└── getLogsByStatus()
```

### Repositories
**Purpose**: Data access using JPA and JDBC

```
CustomerRepository (JPA)
├── findById()
├── findAll()
├── save()
├── delete()
├── findByAccountNumber()
└── existsByAccountNumber()

TransactionRepository (JPA)
├── findById()
├── findAll()
├── save()
├── findByAccountNumberOrderByTransactionDateDesc()
└── findDailyDebitTransactions()

StoredProcedureExecutor (JDBC)
├── processTransaction()
├── createCustomer()
├── updateCustomer()
└── deleteCustomer()
```

### Entities (JPA Mappings)
**Purpose**: Map database tables to Java objects

```
Customer
├── @Id customerId: Long
├── customerName: String
├── accountNumber: String
├── balance: BigDecimal
├── kycStatus: String
├── createdDate: LocalDateTime
└── updatedDate: LocalDateTime

Transaction
├── @Id transactionId: Long
├── accountNumber: String (FK)
├── amount: BigDecimal
├── transactionType: String
├── transactionDate: LocalDateTime
└── status: String

TransactionLog
├── @Id logId: Long
├── accountNumber: String
├── status: String
├── remarks: String
└── createdDate: LocalDateTime
```

### DTOs (Data Transfer Objects)

```
API Request DTOs:
├── CreateCustomerRequest
│   └── customerName, accountNumber
├── UpdateCustomerRequest
│   └── customerName, kycStatus
└── TransactionRequest
    └── accountNumber, amount, transactionType

API Response DTOs:
├── ApiResponse
│   └── status, message, data
├── CustomerResponse
│   └── All customer fields
└── TransactionResponse
    └── All transaction fields
```

## Data Flow Diagrams

### Create Customer Flow
```
HTTP POST /api/customers
         ↓
  CustomerController
         ↓
  validateInput()
         ↓
  CustomerService.createCustomer()
         ↓
  StoredProcedureExecutor.createCustomer()
         ↓
  JDBC → PostgreSQL: usp_CreateCustomer
         ↓
  Return response
         ↓
  HTTP Response 201/400
```

### Process Transaction Flow
```
HTTP POST /api/transactions/process
         ↓
  TransactionController
         ↓
  validateInput()
         ↓
  TransactionService.processTransaction()
         ↓
  StoredProcedureExecutor.processTransaction()
         ↓
  JDBC → PostgreSQL: usp_ProcessTransaction
         ↓
  [Call complex stored procedure with validations]
  ├─ Check account exists
  ├─ Validate KYC status
  ├─ Check balance
  ├─ Validate daily limits
  ├─ Update balance
  ├─ Insert transaction
  └─ Log result
         ↓
  Return result
         ↓
  HTTP Response 200/400
```

### Get Transactions Flow
```
HTTP GET /api/transactions/account/{accountNumber}
         ↓
  TransactionController
         ↓
  TransactionService.getTransactionsByAccountNumber()
         ↓
  TransactionRepository.findByAccountNumber()
         ↓
  JPA → PostgreSQL SELECT
         ↓
  Map to DTOs
         ↓
  HTTP Response 200
```

## Database Operations

### Entity Operations (JPA)
```java
// Create
repository.save(entity);

// Read
repository.findById(id);
repository.findAll();
repository.findByCustomField();

// Update
entity.setField(value);
repository.save(entity);

// Delete
repository.deleteById(id);
```

### Stored Procedure Operations (JDBC)
```java
// Call via StoredProcedureExecutor
Map<String, Object> result = executor.processTransaction(
    accountNumber, 
    amount, 
    transactionType
);

// Extract results
String status = (String) result.get("status");
String message = (String) result.get("message");
```

## Validation Layers

### Layer 1: Request Validation (DTO)
```java
@NotBlank(message = "...")
@Positive(message = "...")
private String field;
```

### Layer 2: Service Validation
```java
if (field == null || field.isEmpty()) {
    throw new IllegalArgumentException("...");
}
```

### Layer 3: Database Constraints
```sql
-- Column constraints
balance NUMERIC(15, 2) NOT NULL
account_number VARCHAR(20) NOT NULL UNIQUE

-- Check constraints
Check (kyc_status IN ('Verified', 'Pending'))
Check (transaction_type IN ('Credit', 'Debit'))

-- Foreign keys
REFERENCES customers(account_number)
```

## API Response Format

### Success Response
```json
{
  "status": "Success",
  "message": "Operation successful",
  "data": {
    // Entity data or null
  }
}
```

### Error Response
```json
{
  "status": "Failed",
  "message": "Error description",
  "data": null
}
```

### HTTP Status Codes
- **200 OK** - Successful GET, PUT
- **201 Created** - Successful POST
- **400 Bad Request** - Validation error
- **404 Not Found** - Resource not found
- **500 Internal Server Error** - Server error

## Configuration

### Database Configuration
**File**: `src/main/resources/application.properties`

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/transactionbanking_db
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.jpa.hibernate.ddl-auto=validate
```

### Logging Configuration
**File**: `src/main/resources/application.properties`

```properties
logging.level.org.isolve.transactionbanking=DEBUG
logging.file.name=logs/application.log
logging.file.max-size=10MB
```

## Common Development Tasks

### Adding a New API Endpoint

1. **Create DTO**
```java
@Data
public class MyRequest {
    @NotBlank
    private String field;
}
```

2. **Add Service Method**
```java
public MyResponse myMethod(MyRequest request) {
    // Business logic
    return response;
}
```

3. **Add Controller Endpoint**
```java
@PostMapping("/my-endpoint")
public ResponseEntity<ApiResponse> myEndpoint(@RequestBody MyRequest request) {
    MyResponse response = service.myMethod(request);
    return ResponseEntity.ok(new ApiResponse("Success", "...", response));
}
```

### Adding a New Stored Procedure

1. **Create SQL in database-schema.sql**
```sql
CREATE OR REPLACE PROCEDURE usp_MyProcedure(
    p_param1 VARCHAR,
    OUT p_result VARCHAR
)
LANGUAGE plpgsql
AS $$
BEGIN
    -- Procedure logic
END;
$$;
```

2. **Add Executor Method**
```java
public Map<String, Object> myProcedure(String param1) {
    // Call procedure via JDBC
}
```

3. **Use in Service**
```java
Map<String, Object> result = executor.myProcedure(param);
```

### Adding Validation

**Option 1: DTO Annotation**
```java
@NotBlank(message = "Name is required")
@Positive(message = "Amount must be positive")
private String name;
```

**Option 2: Service Logic**
```java
if (amount.compareTo(BigDecimal.ZERO) <= 0) {
    throw new IllegalArgumentException("Amount must be positive");
}
```

**Option 3: Database Constraint**
```sql
ALTER TABLE customers ADD CONSTRAINT chk_balance CHECK (balance >= 0);
```

## Logging Usage

### In Controller
```java
log.info("GET /api/customers - Fetching all customers");
log.warn("Customer not found: {}", accountNumber);
log.error("Error fetching customers: ", exception);
```

### In Service
```java
log.debug("Processing transaction for account: {}", accountNumber);
log.error("Transaction failed: {}", errorMessage);
```

### In Repository
```java
log.debug("Executing query for account: {}", accountNumber);
```

## Testing

### Unit Test Template
```java
@SpringBootTest
class MyServiceTest {
    @Autowired
    private MyService service;
    
    @Test
    void testMyMethod() {
        // Arrange
        MyRequest request = new MyRequest(...);
        
        // Act
        MyResponse response = service.myMethod(request);
        
        // Assert
        assertEquals("Expected", response.getField());
    }
}
```

### Integration Test Template
```java
@SpringBootTest
@AutoConfigureMockMvc
class MyControllerTest {
    @Autowired
    private MockMvc mockMvc;
    
    @Test
    void testGetEndpoint() throws Exception {
        mockMvc.perform(get("/api/my-endpoint"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("Success"));
    }
}
```

## Build & Run Commands

```bash
# Build
mvn clean install

# Run
mvn spring-boot:run

# Package
mvn clean package

# Run JAR
java -jar target/transactionbanking-0.0.1-SNAPSHOT.jar

# Run tests
mvn test

# Run specific test
mvn test -Dtest=MyServiceTest
```

## Debugging Tips

### Enable Debug Logging
```properties
logging.level.org.isolve=DEBUG
logging.level.org.hibernate=DEBUG
```

### Check SQL Statements
```properties
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

### Debug Connection Pool
```bash
# Check active connections
psql -U postgres -d transactionbanking_db
\d postgres
```

### View Application Logs
```bash
tail -f logs/application.log
grep ERROR logs/application.log
```

## Performance Optimization

### Query Optimization
- Use indexes on frequently queried columns
- Avoid N+1 queries with proper joins
- Use pagination for large result sets

### Database Optimization
- Analyze query plans
- Use EXPLAIN for slow queries
- Consider partitioning for large tables

### Caching (Future Enhancement)
```java
@Cacheable("customers")
public CustomerResponse getCustomerByAccountNumber(String accountNumber) {
    // ...
}
```

## Security Considerations

### Input Validation
- Always validate user input
- Use parameterized queries (automatic with ORM/JDBC)
- Sanitize output

### Error Handling
- Don't expose internal error details
- Log full errors server-side
- Return generic messages to client

### Authentication (Future)
```java
@PostMapping("/api/customers")
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<ApiResponse> createCustomer(...) {
    // ...
}
```

## Related Files

- **Main Configuration**: `application.properties`
- **Database Setup**: `database-schema.sql`
- **API Docs**: `API_DOCUMENTATION.md`
- **Setup Guide**: `SETUP_GUIDE.md`

## Key Patterns Used

- **MVC Pattern** - Separation of concerns
- **Repository Pattern** - Data access abstraction
- **DTO Pattern** - Encapsulation of request/response
- **Global Exception Handler** - Centralized error handling
- **Service Layer** - Business logic encapsulation

## Important Notes

1. Always start with the **Controller** when adding new features
2. Use **DTOs** for API contracts
3. Implement **validation** at multiple levels
4. Apply **transaction management** for data consistency
5. Log **all important operations**
6. Follow **REST principles** for API design
7. Use **stored procedures** for complex database operations

---

**Last Updated**: May 2, 2024  
**Version**: 1.0.0

