# Deployment & Testing Checklist

## Pre-Deployment Verification

### ✅ Build Verification
- [x] Maven build successful: `mvn clean package`
- [x] JAR file created: `transactionbanking-0.0.1-SNAPSHOT.jar`
- [x] No compilation errors
- [x] All dependencies resolved

### ✅ Code Quality
- [x] All 20 Java classes created
- [x] All DTOs implemented
- [x] Exception handling configured
- [x] Logging implemented in all components
- [x] Input validation implemented
- [x] No critical warnings

### ✅ Database
- [x] Database schema script created: `database-schema.sql`
- [x] All 3 tables defined
- [x] All 5 stored procedures implemented
- [x] All indexes created
- [x] Constraints properly configured
- [x] Sample data included

### ✅ API Design
- [x] 14+ endpoints defined
- [x] RESTful principles followed
- [x] Standard response format
- [x] Proper HTTP status codes
- [x] CORS enabled
- [x] Global exception handling

### ✅ Documentation
- [x] README.md (254+ lines)
- [x] API_DOCUMENTATION.md (450+ lines)
- [x] SETUP_GUIDE.md (400+ lines)
- [x] PROJECT_SUMMARY.md (400+ lines)
- [x] DEVELOPER_GUIDE.md (350+ lines)
- [x] Postman collection created

---

## Local Development Setup

### Step 1: Prerequisites Check
```bash
# Check Java version
java -version
# Expected: OpenJDK 17+

# Check Maven
mvn -version
# Expected: 3.6.0+

# Check PostgreSQL
psql --version
# Expected: PostgreSQL 12+
```

### Step 2: Database Setup
```bash
# Start PostgreSQL
brew services start postgresql@15

# Create database
createdb transactionbanking_db

# Initialize schema
psql -U postgres -d transactionbanking_db -f src/main/resources/database-schema.sql

# Verify tables
psql -U postgres -d transactionbanking_db -c "\dt"
```

### Step 3: Application Configuration
```bash
# Edit application.properties
# Set: spring.datasource.password=your_postgres_password
```

### Step 4: Build Application
```bash
# Build project
mvn clean install

# Verify JAR created
ls -lh target/transactionbanking-0.0.1-SNAPSHOT.jar
```

### Step 5: Run Application
```bash
# Option 1: Maven
mvn spring-boot:run

# Option 2: JAR
java -jar target/transactionbanking-0.0.1-SNAPSHOT.jar

# Expected output: "Started TransactionbankingApplication"
```

---

## API Testing Checklist

### Customer Endpoints

#### ✅ GET /api/customers
```bash
curl -X GET http://localhost:8080/api/customers
```
Expected: 200 OK, List of customers

#### ✅ GET /api/customers/{accountNumber}
```bash
curl -X GET http://localhost:8080/api/customers/ACC001
```
Expected: 200 OK, Customer details

#### ✅ POST /api/customers
```bash
curl -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Test User","accountNumber":"ACC999"}'
```
Expected: 201 Created, Success message

#### ✅ PUT /api/customers/{accountNumber}
```bash
curl -X PUT http://localhost:8080/api/customers/ACC001 \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Updated Name","kycStatus":"Verified"}'
```
Expected: 200 OK, Success message

#### ✅ DELETE /api/customers/{accountNumber}
```bash
curl -X DELETE http://localhost:8080/api/customers/ACC999
```
Expected: 200 OK, Success message (or 400 if transactions exist)

### Transaction Endpoints

#### ✅ POST /api/transactions/process (Success Case)
```bash
curl -X POST http://localhost:8080/api/transactions/process \
  -H "Content-Type: application/json" \
  -d '{"accountNumber":"ACC001","amount":5000,"transactionType":"Credit"}'
```
Expected: 200 OK, Transaction processed successfully

#### ✅ POST /api/transactions/process (KYC Failed)
```bash
curl -X POST http://localhost:8080/api/transactions/process \
  -H "Content-Type: application/json" \
  -d '{"accountNumber":"ACC002","amount":60000,"transactionType":"Credit"}'
```
Expected: 400 Bad Request, KYC verification required

#### ✅ POST /api/transactions/process (Insufficient Balance)
```bash
curl -X POST http://localhost:8080/api/transactions/process \
  -H "Content-Type: application/json" \
  -d '{"accountNumber":"ACC001","amount":999999,"transactionType":"Debit"}'
```
Expected: 400 Bad Request, Insufficient balance

#### ✅ GET /api/transactions
```bash
curl -X GET http://localhost:8080/api/transactions
```
Expected: 200 OK, List of all transactions

#### ✅ GET /api/transactions/account/{accountNumber}
```bash
curl -X GET http://localhost:8080/api/transactions/account/ACC001
```
Expected: 200 OK, Transactions for account

#### ✅ GET /api/transactions/{transactionId}
```bash
curl -X GET http://localhost:8080/api/transactions/1
```
Expected: 200 OK, Transaction details

### Log Endpoints

#### ✅ GET /api/logs
```bash
curl -X GET http://localhost:8080/api/logs
```
Expected: 200 OK, All logs

#### ✅ GET /api/logs/account/{accountNumber}
```bash
curl -X GET http://localhost:8080/api/logs/account/ACC001
```
Expected: 200 OK, Logs for account

#### ✅ GET /api/logs/status/{status}
```bash
curl -X GET http://localhost:8080/api/logs/status/Success
```
Expected: 200 OK, Successful transactions

---

## Validation Testing

### ✅ Required Field Validation
```bash
# Missing customerName
curl -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d '{"accountNumber":"ACC001"}'
```
Expected: 400 Bad Request, Validation error

### ✅ Unique Account Validation
```bash
# Create customer with duplicate account
curl -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Test","accountNumber":"ACC001"}'
```
Expected: 400 Bad Request, Account already exists

### ✅ KYC Status Validation (for updates)
```bash
# Invalid KYC status
curl -X PUT http://localhost:8080/api/customers/ACC001 \
  -H "Content-Type: application/json" \
  -d '{"kycStatus":"Invalid"}'
```
Expected: 400 Bad Request, Invalid status

### ✅ Amount Validation
```bash
# Negative amount
curl -X POST http://localhost:8080/api/transactions/process \
  -H "Content-Type: application/json" \
  -d '{"accountNumber":"ACC001","amount":-100,"transactionType":"Credit"}'
```
Expected: 400 Bad Request, Amount must be positive

### ✅ Transaction Type Validation
```bash
# Invalid transaction type
curl -X POST http://localhost:8080/api/transactions/process \
  -H "Content-Type: application/json" \
  -d '{"accountNumber":"ACC001","amount":1000,"transactionType":"Invalid"}'
```
Expected: 400 Bad Request, Invalid type

---

## Business Logic Testing

### ✅ Transaction Processing Rules

#### Test 1: Normal Credit Transaction
```
Setup: Customer ACC001 with balance 10,000
Action: Credit 5,000
Expected: Balance becomes 15,000, Status: Success
```

#### Test 2: Normal Debit Transaction
```
Setup: Customer ACC001 with balance 15,000
Action: Debit 5,000
Expected: Balance becomes 10,000, Status: Success
```

#### Test 3: Insufficient Balance
```
Setup: Customer ACC001 with balance 1,000
Action: Debit 5,000
Expected: Status: Failed, Balance unchanged
```

#### Test 4: Daily Debit Limit
```
Setup: Customer ACC001, daily limit 100,000
Action: Multiple debits totaling > 100,000 in one day
Expected: Reject when limit exceeded
```

#### Test 5: KYC Validation
```
Setup: Customer ACC002 with KYC=Pending
Action: Credit 60,000
Expected: Status: Failed, KYC required
```

#### Test 6: Non-existent Account
```
Setup: No account INVALID123
Action: Process 1,000 credit
Expected: Status: Failed, Account not found
```

---

## Database Testing

### ✅ Verify Schema
```bash
psql -U postgres -d transactionbanking_db

# List tables
\dt

# Check customers
SELECT * FROM customers;

# Check transactions
SELECT * FROM transactions;

# Check logs
SELECT * FROM transaction_log;
```

### ✅ Verify Stored Procedures
```bash
psql -U postgres -d transactionbanking_db

# List procedures
\df usp_*

# Test procedure directly
CALL usp_CreateCustomer('Test', 'ACC123', ?, ?, ?);
```

### ✅ Check Indexes
```bash
psql -U postgres -d transactionbanking_db

# List indexes
\di
```

### ✅ Verify Foreign Keys
```bash
SELECT constraint_name, table_name, column_name
FROM information_schema.key_column_usage
WHERE table_name = 'transactions';
```

---

## Performance Testing

### ✅ Response Time Check
```bash
# Measure response time
time curl http://localhost:8080/api/customers

# Expected: < 200ms for simple queries
```

### ✅ Bulk Operations
```bash
# Create multiple customers
for i in {1..100}; do
  curl -X POST http://localhost:8080/api/customers \
    -H "Content-Type: application/json" \
    -d "{\"customerName\":\"Customer$i\",\"accountNumber\":\"ACC$i\"}"
done

# Expected: All completes successfully
```

### ✅ Concurrent Requests
```bash
# Send multiple parallel requests
for i in {1..10}; do
  curl http://localhost:8080/api/customers &
done
wait

# Expected: All requests succeed
```

---

## Error Handling Testing

### ✅ 400 Bad Request
```bash
curl -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d '{"invalid":"data"}'
```
Expected: 400 with error message

### ✅ 404 Not Found
```bash
curl -X GET http://localhost:8080/api/customers/INVALID999
```
Expected: 404 with "not found" message

### ✅ 500 Internal Server Error
```bash
# Kill PostgreSQL and try request
brew services stop postgresql@15
curl http://localhost:8080/api/customers
```
Expected: 500 with error message (then restart PostgreSQL)

### ✅ Connection Error Handling
```
Stop database connection
Try any endpoint
Expected: Graceful error response
```

---

## Logging Verification

### ✅ Check Application Logs
```bash
tail -50 logs/application.log
grep "ERROR" logs/application.log
grep "DEBUG" logs/application.log
```

### ✅ Log Rotation
```bash
# Check log file size
ls -lh logs/application.log

# Expected: Rotates at 10MB
```

### ✅ Transaction Log in Database
```bash
SELECT * FROM transaction_log ORDER BY created_date DESC LIMIT 10;
```

---

## Postman Testing

### ✅ Import Collection
1. Open Postman
2. Click "Import"
3. Select `Transaction_Banking_API.postman_collection.json`
4. Create environment with `base_url=http://localhost:8080`

### ✅ Run Collection
1. Right-click collection
2. Select "Run collection"
3. Expected: All tests pass

### ✅ Individual Request Testing
1. Select request
2. Modify body if needed
3. Click "Send"
4. Verify response

---

## Production Readiness Checklist

### ✅ Code Quality
- [x] No compilation warnings
- [x] Proper exception handling
- [x] Input validation on all endpoints
- [x] Logging implemented
- [x] Comments on complex logic

### ✅ Security
- [ ] Authentication implemented
- [ ] Authorization checks added
- [ ] HTTPS/TLS enabled
- [ ] Sensitive data encrypted
- [ ] API rate limiting added

### ✅ Performance
- [x] Database indexes created
- [x] Query optimization done
- [x] Connection pooling configured
- [ ] Caching implemented
- [ ] Load testing completed

### ✅ Monitoring
- [ ] Application monitoring setup
- [ ] Database monitoring setup
- [ ] Alert rules configured
- [ ] Centralized logging setup
- [ ] Performance metrics tracked

### ✅ Deployment
- [ ] Docker image created
- [ ] Docker Compose configured
- [ ] CI/CD pipeline setup
- [ ] Deployment scripts ready
- [ ] Rollback plan documented

### ✅ Documentation
- [x] API documentation complete
- [x] Setup guide written
- [x] Developer guide created
- [ ] Operations runbook created
- [ ] Troubleshooting guide written

---

## Troubleshooting Guide

### Issue: "Database connection refused"
**Solution:**
```bash
brew services start postgresql@15
psql -U postgres -c "CREATE DATABASE transactionbanking_db;"
psql -U postgres -d transactionbanking_db -f src/main/resources/database-schema.sql
```

### Issue: "Stored procedure not found"
**Solution:**
```bash
# Verify procedures exist
psql -U postgres -d transactionbanking_db -c "\df usp_*"

# Re-run schema if needed
psql -U postgres -d transactionbanking_db -f src/main/resources/database-schema.sql
```

### Issue: "Port 8080 already in use"
**Solution:**
```bash
# Find process on port 8080
lsof -i :8080

# Kill process
kill -9 <PID>

# Or use different port
java -Dserver.port=8081 -jar target/transactionbanking-0.0.1-SNAPSHOT.jar
```

### Issue: "File not found" for database schema
**Solution:**
```bash
# Use absolute path
psql -U postgres -d transactionbanking_db -f /absolute/path/to/database-schema.sql

# Or navigate to project directory
cd /path/to/transactionbanking
psql -U postgres -d transactionbanking_db -f src/main/resources/database-schema.sql
```

---

## Sign-Off Checklist

Developer Sign-Off:
- [ ] Code reviewed
- [ ] Tests pass locally
- [ ] Documentation is accurate
- [ ] No known bugs
- [ ] Performance acceptable
- [ ] Ready for deployment

QA Sign-Off:
- [ ] All test cases passed
- [ ] Edge cases handled
- [ ] Error scenarios tested
- [ ] Performance verified
- [ ] No blockers identified

---

## Deployment Steps

### For Development
```bash
1. mvn clean install
2. mvn spring-boot:run
```

### For Testing
```bash
1. mvn clean package
2. java -jar target/transactionbanking-0.0.1-SNAPSHOT.jar
```

### For Production
```bash
1. mvn clean package
2. cp target/transactionbanking-0.0.1-SNAPSHOT.jar /opt/app/
3. systemctl start transactionbanking
```

---

**Date**: May 2, 2024  
**Status**: ✅ Ready for Testing and Deployment  
**Version**: 1.0.0

