# Transaction Banking System - Spring Boot Application

A comprehensive Spring Boot application integrated with PostgreSQL Stored Procedures for customer and transaction management with advanced business logic validation and logging.

## Features

✅ **Customer Management (CRUD)**
- Create new customers
- Retrieve customer details
- Update customer information and KYC status
- Delete customers (with transaction validation)

✅ **Transaction Processing**
- Process credit and debit transactions
- Comprehensive validation and business logic:
  - Account existence verification
  - KYC status validation (KYC required for transactions > 50,000)
  - Insufficient balance check
  - Daily debit limit enforcement (100,000 limit)
- Transaction history tracking

✅ **Advanced Logging**
- Transaction logs for all operations (Success/Failed)
- Detailed remarks for each transaction
- Trace all operations by account number or status

✅ **Database Design**
- 3 main tables: Customers, Transactions, Transaction_Log
- Optimized indexes for performance
- Stored procedures for complex business logic
- Foreign key constraints

## Technology Stack

- **Framework**: Spring Boot 4.0.6
- **Language**: Java 17
- **ORM**: JPA/Hibernate
- **Database**: PostgreSQL
- **Build Tool**: Maven
- **Logging**: SLF4J with Logback
- **Validation**: Jakarta Validation API

## Prerequisites

- Java 17 or higher
- PostgreSQL 12 or higher
- Maven 3.6 or higher
- Git (optional)

## Installation & Setup

### 1. Database Setup

```bash
# Connect to PostgreSQL
psql -U postgres

# Create database
CREATE DATABASE transactionbanking_db;

# Switch to the new database
\c transactionbanking_db

# Run the schema script
\i /path/to/database-schema.sql
```

Or use the SQL file provided:
```bash
psql -U postgres -d transactionbanking_db -f src/main/resources/database-schema.sql
```

### 2. Configure Database Connection

Edit `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/transactionbanking_db
spring.datasource.username=postgres
spring.datasource.password=your_password
```

### 3. Build the Application

```bash
mvn clean install
```

### 4. Run the Application

```bash
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

## API Endpoints

### Customer Management APIs

#### 1. Get All Customers
```
GET /api/customers
```
**Response:**
```json
{
  "status": "Success",
  "message": "Customers retrieved successfully",
  "data": [
    {
      "customerId": 1,
      "customerName": "John Doe",
      "accountNumber": "ACC001",
      "balance": 100000.00,
      "kycStatus": "Verified",
      "createdDate": "2024-01-15T10:30:00",
      "updatedDate": "2024-01-15T10:30:00"
    }
  ]
}
```

#### 2. Get Customer by Account Number
```
GET /api/customers/{accountNumber}
```
**Example:** `GET /api/customers/ACC001`

#### 3. Create Customer
```
POST /api/customers
Content-Type: application/json

{
  "customerName": "Jane Smith",
  "accountNumber": "ACC003"
}
```

**Response:**
```json
{
  "status": "Success",
  "message": "Customer created successfully",
  "data": {
    "customerId": 3,
    "status": "Success",
    "message": "Customer created successfully"
  }
}
```

#### 4. Update Customer
```
PUT /api/customers/{accountNumber}
Content-Type: application/json

{
  "customerName": "John Doe Updated",
  "kycStatus": "Verified"
}
```

#### 5. Delete Customer
```
DELETE /api/customers/{accountNumber}
```

### Transaction Processing APIs

#### 1. Get All Transactions
```
GET /api/transactions
```

#### 2. Get Transactions by Account
```
GET /api/transactions/account/{accountNumber}
```
**Example:** `GET /api/transactions/account/ACC001`

#### 3. Get Transaction by ID
```
GET /api/transactions/{transactionId}
```

#### 4. Process Transaction
```
POST /api/transactions/process
Content-Type: application/json

{
  "accountNumber": "ACC001",
  "amount": 5000.00,
  "transactionType": "Debit"
}
```

**Response (Success):**
```json
{
  "status": "Success",
  "message": "Transaction processed successfully",
  "data": {
    "status": "Success",
    "message": "Transaction processed successfully"
  }
}
```

**Response (Failed - Insufficient Balance):**
```json
{
  "status": "Failed",
  "message": "Insufficient balance for this transaction"
}
```

**Response (Failed - Daily Limit Exceeded):**
```json
{
  "status": "Failed",
  "message": "Daily debit limit exceeded (100,000)"
}
```

### Transaction Log APIs

#### 1. Get All Transaction Logs
```
GET /api/logs
```

#### 2. Get Logs by Account Number
```
GET /api/logs/account/{accountNumber}
```

#### 3. Get Logs by Status
```
GET /api/logs/status/{status}
```
**Example:** `GET /api/logs/status/Success` or `GET /api/logs/status/Failed`

## Business Logic Validations

### Transaction Processing Rules

1. **Account Existence Validation**
   - Transaction rejected if account doesn't exist

2. **KYC Status Validation**
   - Pending KYC: Transactions > 50,000 are rejected
   - Message: "KYC verification required for transactions above 50,000"

3. **Balance Validation**
   - Debit transactions: Account balance must be ≥ transaction amount
   - Message: "Insufficient balance for this transaction"

4. **Daily Debit Limit**
   - Maximum daily debit limit: 100,000
   - Cumulative debit transactions per day checked
   - Message: "Daily debit limit exceeded (100,000)"

5. **Balance Update**
   - Credit: Balance += Amount
   - Debit: Balance -= Amount

### Customer Deletion Rules

- Customers with existing transactions cannot be deleted
- Message: "Cannot delete customer with existing transactions"
- Soft delete or complete restriction based on configuration

## Database Schema

### Customers Table
```sql
CREATE TABLE customers (
  customer_id BIGSERIAL PRIMARY KEY,
  customer_name VARCHAR(100) NOT NULL,
  account_number VARCHAR(20) NOT NULL UNIQUE,
  balance NUMERIC(15, 2) DEFAULT 0.00,
  kyc_status VARCHAR(20) DEFAULT 'Pending',
  created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

### Transactions Table
```sql
CREATE TABLE transactions (
  transaction_id BIGSERIAL PRIMARY KEY,
  account_number VARCHAR(20) NOT NULL REFERENCES customers(account_number),
  amount NUMERIC(15, 2) NOT NULL,
  transaction_type VARCHAR(10) NOT NULL,
  transaction_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  status VARCHAR(20) DEFAULT 'Completed'
);
```

### Transaction_Log Table
```sql
CREATE TABLE transaction_log (
  log_id BIGSERIAL PRIMARY KEY,
  account_number VARCHAR(20) NOT NULL,
  status VARCHAR(20) NOT NULL,
  remarks VARCHAR(500),
  created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

## Stored Procedures

### 1. usp_ProcessTransaction
Handles complex transaction processing with all validations
- Input: account_number, amount, transaction_type
- Output: status, message

### 2. usp_GetTransactionsByAccount
Retrieves transactions for a specific account
- Input: account_number
- Output: List of transactions

### 3. usp_CreateCustomer
Creates a new customer with unique account validation
- Input: customer_name, account_number
- Output: customer_id, status, message

### 4. usp_UpdateCustomer
Updates customer details and KYC status
- Input: account_number, customer_name, kyc_status
- Output: status, message

### 5. usp_DeleteCustomer
Deletes customer with transaction validation
- Input: account_number
- Output: status, message

## Logging Configuration

Logs are configured in `application.properties`:

```properties
logging.level.root=INFO
logging.level.org.isolve.transactionbanking=DEBUG
logging.file.name=logs/application.log
logging.file.max-size=10MB
logging.file.max-history=10
```

- **INFO**: General application information
- **DEBUG**: Detailed debugging information
- **Log files**: Stored in `logs/application.log`
- **Max file size**: 10MB with 10 backup files

## Error Handling

The application includes a Global Exception Handler that manages:

- **400 Bad Request**: Validation errors, illegal arguments
- **404 Not Found**: Resource not found
- **500 Internal Server Error**: Unexpected errors

All errors return a standardized response:
```json
{
  "status": "Failed",
  "message": "Error description"
}
```

## Example Workflow

### 1. Create a Customer
```bash
curl -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d '{
    "customerName": "John Smith",
    "accountNumber": "ACC100"
  }'
```

### 2. Process a Credit Transaction
```bash
curl -X POST http://localhost:8080/api/transactions/process \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "ACC100",
    "amount": 10000.00,
    "transactionType": "Credit"
  }'
```

### 3. Process a Debit Transaction
```bash
curl -X POST http://localhost:8080/api/transactions/process \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "ACC100",
    "amount": 5000.00,
    "transactionType": "Debit"
  }'
```

### 4. Retrieve Transaction History
```bash
curl -X GET http://localhost:8080/api/transactions/account/ACC100
```

### 5. Check Transaction Logs
```bash
curl -X GET http://localhost:8080/api/logs/account/ACC100
```

### 6. Update Customer KYC Status
```bash
curl -X PUT http://localhost:8080/api/customers/ACC100 \
  -H "Content-Type: application/json" \
  -d '{
    "customerName": "John Smith",
    "kycStatus": "Verified"
  }'
```

## Project Structure

```
transactionbanking/
├── src/main/java/org/isolve/transactionbanking/
│   ├── controller/
│   │   ├── CustomerController.java
│   │   ├── TransactionController.java
│   │   └── TransactionLogController.java
│   ├── dto/
│   │   ├── ApiResponse.java
│   │   ├── CreateCustomerRequest.java
│   │   ├── UpdateCustomerRequest.java
│   │   ├── TransactionRequest.java
│   │   ├── TransactionResponse.java
│   │   └── CustomerResponse.java
│   ├── entity/
│   │   ├── Customer.java
│   │   ├── Transaction.java
│   │   └── TransactionLog.java
│   ├── exception/
│   │   └── GlobalExceptionHandler.java
│   ├── repository/
│   │   ├── CustomerRepository.java
│   │   ├── TransactionRepository.java
│   │   ├── TransactionLogRepository.java
│   │   └── StoredProcedureExecutor.java
│   ├── service/
│   │   ├── CustomerService.java
│   │   ├── TransactionService.java
│   │   └── TransactionLogService.java
│   └── TransactionbankingApplication.java
├── src/main/resources/
│   ├── application.properties
│   └── database-schema.sql
└── pom.xml
```

## Important Notes

1. **Database**: PostgreSQL must be running and accessible
2. **Schema**: Execute `database-schema.sql` before running the application
3. **Validation**: All inputs are validated at both DTO and business logic levels
4. **Transactions**: All database operations are transactional
5. **Logging**: All operations are logged for audit trail

## Troubleshooting

### Connection Issues
```
ERROR: connection to server at "localhost" (::1), port 5432 failed
```
- Ensure PostgreSQL is running
- Check database credentials in `application.properties`

### Schema Not Found
```
ERROR: relation "customers" does not exist
```
- Execute `database-schema.sql` on the database
- Verify the database name matches

### Stored Procedure Not Found
```
ERROR: function usp_processtransaction does not exist
```
- Ensure all stored procedures are created in the database
- PostgreSQL is case-sensitive for function names

## Future Enhancements

- [ ] Add JWT authentication
- [ ] Implement role-based access control (RBAC)
- [ ] Add transaction scheduling
- [ ] Implement batch processing
- [ ] Add analytics and reporting
- [ ] Setup monitoring and alerts
- [ ] Add API rate limiting

## Support

For questions or issues, please contact the development team or refer to the Spring Boot documentation: https://docs.spring.io/spring-boot/

## License

This project is licensed under the MIT License.

---

**Version**: 1.0.0  
**Last Updated**: May 2, 2024

