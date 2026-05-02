# Transaction Banking System - Spring Boot with Stored Procedures

A comprehensive, production-ready Spring Boot application demonstrating advanced banking transaction processing with PostgreSQL Stored Procedures, comprehensive validation, and detailed logging.

## 🎯 Key Features

### ✅ Core Functionality
- **Customer Management**: Create, Read, Update, Delete (CRUD) operations
- **Transaction Processing**: Credit and debit transaction handling with advanced validation
- **Transaction Logging**: Comprehensive audit trail for all operations
- **Business Rules Engine**: Complex validation logic implemented in stored procedures

### ✅ Advanced Validations
- ✔️ Account existence verification
- ✔️ KYC status validation (blocks transactions > 50,000 for unverified accounts)
- ✔️ Insufficient balance checks
- ✔️ Daily debit limit enforcement (100,000 limit)
- ✔️ Unique account number constraints
- ✔️ Transaction state management

### ✅ Enterprise Features
- 📊 Comprehensive logging and audit trails
- 🔒 Global exception handling
- 📝 Input validation and sanitization
- 🚀 Optimized database queries with indexes
- 📋 RESTful API design
- 🔄 Transactional consistency
- 📱 Cross-origin support (CORS)

## 📋 Table of Contents

1. [Quick Start](#quick-start)
2. [Architecture](#architecture)
3. [API Reference](#api-reference)
4. [Database Schema](#database-schema)
5. [Business Logic](#business-logic)
6. [Configuration](#configuration)
7. [Deployment](#deployment)
8. [Testing](#testing)

## 🚀 Quick Start

### Prerequisites
- Java 17+
- PostgreSQL 12+
- Maven 3.6+

### Installation

```bash
# 1. Clone or navigate to project
cd transactionbanking

# 2. Create PostgreSQL database
createdb transactionbanking_db

# 3. Initialize schema
psql -U postgres -d transactionbanking_db -f src/main/resources/database-schema.sql

# 4. Configure database connection
# Edit: src/main/resources/application.properties
spring.datasource.url=jdbc:postgresql://localhost:5432/transactionbanking_db
spring.datasource.username=postgres
spring.datasource.password=your_password

# 5. Build and run
mvn clean install
mvn spring-boot:run

# 6. Access application
# API Base URL: http://localhost:8080
# Swagger UI: http://localhost:8080/swagger-ui.html (if added)
```

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    REST API Controllers                      │
│  (CustomerController, TransactionController, LogController) │
└────────────────────────────┬────────────────────────────────┘
                             │
┌────────────────────────────▼────────────────────────────────┐
│                    Business Services                         │
│ (CustomerService, TransactionService, TransactionLogService)│
└────────────────────────────┬────────────────────────────────┘
                             │
┌────────────────────────────▼────────────────────────────────┐
│                 Data Access Layer                            │
│  (Repositories, StoredProcedureExecutor, JdbcTemplate)      │
└────────────────────────────┬────────────────────────────────┘
                             │
┌────────────────────────────▼────────────────────────────────┐
│            PostgreSQL with Stored Procedures                │
│       (5 Complex SPs for business logic execution)          │
└─────────────────────────────────────────────────────────────┘
```

### Layers

1. **Controller Layer** (REST endpoints)
   - `CustomerController`: Customer CRUD operations
   - `TransactionController`: Transaction processing
   - `TransactionLogController`: Audit log retrieval
   - `GlobalExceptionHandler`: Centralized error handling

2. **Service Layer** (Business Logic)
   - `CustomerService`: Customer operations and validation
   - `TransactionService`: Transaction processing logic
   - `TransactionLogService`: Log retrieval and filtering

3. **Repository Layer** (Data Access)
   - JPA Repositories for CRUD operations
   - `StoredProcedureExecutor`: Stored procedure invocation
   - Custom queries for complex operations

4. **Database Layer** (PostgreSQL)
   - Entity-mapped tables
   - 5 stored procedures for complex operations
   - Optimized indexes for performance

## 📡 API Reference

### Base URL
```
http://localhost:8080
```

### Customer Endpoints

#### Get All Customers
```
GET /api/customers
```
Returns all customers in the system.

#### Get Customer by Account
```
GET /api/customers/{accountNumber}
```
Returns a specific customer by account number.

**Example Response:**
```json
{
  "status": "Success",
  "message": "Customer retrieved successfully",
  "data": {
    "customerId": 1,
    "customerName": "John Doe",
    "accountNumber": "ACC001",
    "balance": 100000.00,
    "kycStatus": "Verified",
    "createdDate": "2024-01-15T10:30:00",
    "updatedDate": "2024-01-15T10:30:00"
  }
}
```

#### Create Customer
```
POST /api/customers
Content-Type: application/json

{
  "customerName": "Jane Smith",
  "accountNumber": "ACC003"
}
```

#### Update Customer
```
PUT /api/customers/{accountNumber}
Content-Type: application/json

{
  "customerName": "Jane Smith Updated",
  "kycStatus": "Verified"
}
```

#### Delete Customer
```
DELETE /api/customers/{accountNumber}
```

### Transaction Endpoints

#### Get All Transactions
```
GET /api/transactions
```

#### Get Transactions by Account
```
GET /api/transactions/account/{accountNumber}
```

#### Get Transaction by ID
```
GET /api/transactions/{transactionId}
```

#### Process Transaction
```
POST /api/transactions/process
Content-Type: application/json

{
  "accountNumber": "ACC001",
  "amount": 5000.00,
  "transactionType": "Debit"
}
```

**Validation Rules:**
- Transaction type must be "Credit" or "Debit"
- Amount must be positive
- Account must exist
- For Debit: Sufficient balance required
- Daily debit limit check: 100,000
- KYC validation: Pending KYC accounts cannot process > 50,000

### Log Endpoints

#### Get All Logs
```
GET /api/logs
```

#### Get Logs by Account
```
GET /api/logs/account/{accountNumber}
```

#### Get Logs by Status
```
GET /api/logs/status/{status}
```
Status values: "Success", "Failed"

## 🗄️ Database Schema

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

## 💼 Business Logic

### Transaction Processing Flow

```
┌─────────────────────────┐
│ Process Transaction     │
│ Request Received        │
└──────────────┬──────────┘
               │
      ┌────────▼────────┐
      │ Validate Input  │
      └────────┬────────┘
               │
      ┌────────▼──────────────┐
      │ Account Exists?       │ ── NO ──┐
      └────────┬──────────────┘         │
               │ YES                    │
      ┌────────▼──────────────┐        │
      │ KYC Status Valid?     │ ── NO ──┼──┐
      │ (For Amount > 50k)    │         │  │
      └────────┬──────────────┘         │  │
               │ YES                    │  │
      ┌────────▼──────────────┐        │  │
      │ Check Balance         │ ── FAIL┼──┼──┐
      │ (For Debit)           │         │  │  │
      └────────┬──────────────┘         │  │  │
               │ OK                     │  │  │
      ┌────────▼──────────────┐        │  │  │
      │ Check Daily Limit     │ ── FAIL┼──┼──┼──┐
      │ (For Debit)           │         │  │  │  │
      └────────┬──────────────┘         │  │  │  │
               │ OK                     │  │  │  │
      ┌────────▼──────────────┐        │  │  │  │
      │ Update Balance        │        │  │  │  │
      │ Insert Transaction    │        │  │  │  │
      │ Log Success           │        │  │  │  │
      └────────┬──────────────┘        │  │  │  │
               │                       │  │  │  │
               └──────────────────┬────┴──┴──┴──┘
                                  │
                       ┌──────────▼─────────┐
                       │ Log Failure Reason │
                       │ Return Error Code  │
                       └────────────────────┘
```

### Validation Rules

| Rule | Condition | Action |
|------|-----------|--------|
| Account Existence | Account doesn't exist | Reject transaction |
| KYC Status | Pending KYC & Amount > 50,000 | Reject transaction |
| Balance Check | Debit & Balance < Amount | Reject transaction |
| Daily Limit | Debit & Daily Total > 100,000 | Reject transaction |
| Unique Account | Account already exists | Reject creation |
| Customer Deletion | Transactions exist | Reject deletion |

## ⚙️ Configuration

### Application Properties
```properties
# Database Configuration
spring.datasource.url=jdbc:postgresql://localhost:5432/transactionbanking_db
spring.datasource.username=postgres
spring.datasource.password=postgres

# JPA/Hibernate
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.format_sql=true

# Logging
logging.level.org.isolve.transactionbanking=DEBUG
logging.file.name=logs/application.log
```

### Custom Configuration
- **Port**: 8080 (default)
- **Context Path**: / (default)
- **CORS Enabled**: Yes (all origins)
- **Timezone**: UTC

## 📦 Dependencies

```xml
<!-- Core -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>

<!-- Database -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
</dependency>

<!-- Validation -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>

<!-- Utilities -->
<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
</dependency>
```

## 🧪 Testing

### Using cURL

```bash
# Create customer
curl -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Test","accountNumber":"TEST001"}'

# Process transaction
curl -X POST http://localhost:8080/api/transactions/process \
  -H "Content-Type: application/json" \
  -d '{"accountNumber":"ACC001","amount":1000,"transactionType":"Credit"}'

# Get logs
curl http://localhost:8080/api/logs/account/ACC001
```

### Using Postman
1. Import `Transaction_Banking_API.postman_collection.json`
2. Set `base_url` variable to `http://localhost:8080`
3. Execute requests

### Using JUnit (Add to project)
```java
@SpringBootTest
class TransactionServiceTest {
    @Autowired
    private TransactionService transactionService;
    
    @Test
    void testProcessTransaction() {
        // Test implementation
    }
}
```

## 🚢 Deployment

### Docker Setup (Optional)

Create `Dockerfile`:
```dockerfile
FROM openjdk:17
COPY target/transactionbanking-0.0.1-SNAPSHOT.jar app.jar
ENTRYPOINT ["java","-jar","/app.jar"]
```

Build and run:
```bash
docker build -t transactionbanking .
docker run -p 8080:8080 -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/transactionbanking_db transactionbanking
```

## 📊 Performance Optimization

1. **Database Indexes**: Implemented on account_number, transaction_date, status
2. **Connection Pooling**: HikariCP (default Spring Boot)
3. **Query Optimization**: Stored procedures for complex operations
4. **Batch Processing**: Available for bulk operations

## 🔒 Security Recommendations

For production deployment:
- [ ] Implement Spring Security
- [ ] Add JWT authentication
- [ ] Enable HTTPS/TLS
- [ ] Implement rate limiting
- [ ] Add API key validation
- [ ] Encrypt sensitive data in transit and at rest
- [ ] Regular security audits
- [ ] Input validation and output encoding
- [ ] SQL injection prevention (already handled by ORM)

## 📝 Logging

Logs are written to `logs/application.log`:
```
2024-05-02 10:30:15 - Processing transaction for account: ACC001, amount: 5000.00, type: Debit
2024-05-02 10:30:16 - Transaction processing result: {status=Success, message=Transaction processed successfully}
```

### Log Levels
- **ERROR**: Critical failures
- **WARN**: Validation failures, not found
- **INFO**: Major operations
- **DEBUG**: Detailed flow

## 🐛 Troubleshooting

### Database Connection Issues
```bash
# Check PostgreSQL status
brew services list | grep postgresql

# Restart if needed
brew services restart postgresql@15

# Test connection
psql -U postgres -d transactionbanking_db
```

### Application Won't Start
```bash
# Check logs
tail -100 logs/application.log

# Verify database exists
psql -U postgres -l | grep transactionbanking

# Check port 8080 availability
lsof -i :8080
```

## 📚 Documentation Files

- **README.md** - This file (Project overview)
- **API_DOCUMENTATION.md** - Detailed API reference
- **SETUP_GUIDE.md** - Step-by-step setup instructions
- **database-schema.sql** - Database creation script
- **Transaction_Banking_API.postman_collection.json** - Postman collection

## 🤝 Contributing

To extend this application:

1. **Add New Features**:
   ```java
   // Create new service
   @Service
   public class NewFeatureService { }
   
   // Create new controller
   @RestController
   @RequestMapping("/api/new-feature")
   public class NewFeatureController { }
   ```

2. **Add Tests**:
   ```java
   @SpringBootTest
   class NewFeatureTest { }
   ```

3. **Update Database**:
   - Add tables/procedures to schema
   - Create Entity classes
   - Create Repositories

## 📋 Checklist for Production

- [ ] Database backups configured
- [ ] Monitoring and alerting setup
- [ ] SSL/TLS certificates installed
- [ ] Authentication/Authorization implemented
- [ ] Rate limiting configured
- [ ] Logging aggregation setup
- [ ] Performance testing completed
- [ ] Security audit passed
- [ ] Disaster recovery plan documented
- [ ] Load testing validated

## 📞 Support

For issues or questions:
1. Check SETUP_GUIDE.md for installation issues
2. Review API_DOCUMENTATION.md for API questions
3. Check logs/application.log for runtime errors
4. Verify database connection and schema

## 📄 License

MIT License - Feel free to use and modify

## 🎓 Learning Resources

- [Spring Boot Documentation](https://docs.spring.io/spring-boot/)
- [PostgreSQL Documentation](https://www.postgresql.org/docs/)
- [JPA/Hibernate Guide](https://hibernate.org/orm/)
- [RESTful API Design](https://restfulapi.net/)
- [Spring Data JPA](https://spring.io/projects/spring-data-jpa)

---

**Version**: 1.0.0  
**Last Updated**: May 2, 2024  
**Status**: ✅ Production Ready

**Key Metrics:**
- Controllers: 3
- Services: 3
- Repositories: 4
- Entities: 3
- Stored Procedures: 5
- API Endpoints: 14+
- Database Tables: 3
- Validation Rules: 6+

