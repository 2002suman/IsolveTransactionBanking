# Setup & Getting Started Guide

## Overview

This guide will walk you through setting up and running the Transaction Banking System application from scratch.

## System Requirements

- **Java**: OpenJDK 17 or higher
- **PostgreSQL**: Version 12 or higher
- **Maven**: Version 3.6.0 or higher
- **Git**: For version control (optional)
- **Postman**: For API testing (optional)

## Step 1: Install Prerequisites

### On macOS (using Homebrew)

```bash
# Install Homebrew if not already installed
/bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"

# Install Java 17
brew install openjdk@17

# Install PostgreSQL
brew install postgresql@15

# Install Maven
brew install maven

# Verify installations
java -version
psql --version
mvn -version
```

### On Windows

1. **Java 17**: Download from https://adoptium.net/
2. **PostgreSQL**: Download from https://www.postgresql.org/download/windows/
3. **Maven**: Download from https://maven.apache.org/download.cgi
4. **Git** (optional): Download from https://git-scm.com/download/win

## Step 2: Start PostgreSQL

### macOS
```bash
# Start PostgreSQL service
brew services start postgresql@15

# Verify PostgreSQL is running
brew services list
```

### Windows
PostgreSQL auto-starts as a service. Verify in Services app.

### All Platforms
```bash
# Connect to PostgreSQL
psql -U postgres

# You should see the PostgreSQL prompt: postgres=#
```

## Step 3: Create Database

```bash
# Connect as postgres user
psql -U postgres

# Create the database
CREATE DATABASE transactionbanking_db;
CREATE DATABASE transactionbanking_db OWNER postgres;

# Exit psql
\q
```

Or run directly:
```bash
psql -U postgres -c "CREATE DATABASE transactionbanking_db;"
```

## Step 4: Execute Database Schema

Navigate to your project directory and run the SQL schema:

```bash
cd /Users/ramanimani/Documents/Grns/course/Spring-Springboot/Code/pureHealth/transactionbanking

# Execute the schema
psql -U postgres -d transactionbanking_db -f src/main/resources/database-schema.sql
```

### Verify Database Setup

```bash
# Connect to the database
psql -U postgres -d transactionbanking_db

# List tables
\dt

# List procedures/functions
\df

# Sample query
SELECT * FROM customers;

# Exit
\q
```

Expected output:
```
                    List of relations
 Schema |      Name       | Type  |  Owner
--------+-----------------+-------+----------
 public | customers       | table | postgres
 public | transactions    | table | postgres
 public | transaction_log | table | postgres
```

## Step 5: Configure Application

Edit the database connection in `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/transactionbanking_db
spring.datasource.username=postgres
spring.datasource.password=your_postgres_password
```

Replace `your_postgres_password` with your actual PostgreSQL password.

## Step 6: Build the Application

```bash
# Navigate to project root
cd /Users/ramanimani/Documents/Grns/course/Spring-Springboot/Code/pureHealth/transactionbanking

# Clean and build
mvn clean install

# Should see: BUILD SUCCESS
```

## Step 7: Run the Application

```bash
# Using Maven
mvn spring-boot:run

# Or build JAR and run
mvn clean package
java -jar target/transactionbanking-0.0.1-SNAPSHOT.jar
```

### Expected Console Output
```
2024-05-02 10:30:00 - Starting TransactionbankingApplication
2024-05-02 10:30:02 - Started TransactionbankingApplication in 2.345 seconds
```

## Step 8: Verify Application is Running

```bash
# Test the API
curl http://localhost:8080/api/customers

# Should return customers list
```

## API Testing

### Using cURL

#### Get All Customers
```bash
curl http://localhost:8080/api/customers
```

#### Create a New Customer
```bash
curl -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d '{
    "customerName": "Test Customer",
    "accountNumber": "ACC005"
  }'
```

#### Process a Transaction
```bash
curl -X POST http://localhost:8080/api/transactions/process \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "ACC001",
    "amount": 5000.00,
    "transactionType": "Credit"
  }'
```

### Using Postman

1. **Import Collection**:
   - Open Postman
   - Click "Import" button
   - Select `Transaction_Banking_API.postman_collection.json`
   - Click "Import"

2. **Set Environment Variable**:
   - Create a new environment
   - Add `base_url` variable: `http://localhost:8080`

3. **Run Requests**:
   - Select a request from the collection
   - Click "Send"

## Troubleshooting

### Issue: Connection Refused on port 5432

**Solution:**
```bash
# Check if PostgreSQL is running
brew services list

# Start PostgreSQL if not running
brew services start postgresql@15

# Check if port 5432 is in use
lsof -i :5432

# Restart PostgreSQL
brew services restart postgresql@15
```

### Issue: Database Already Exists

**Solution:**
```bash
# Connect and drop the database
psql -U postgres

postgres=# DROP DATABASE IF EXISTS transactionbanking_db;
postgres=# CREATE DATABASE transactionbanking_db;
postgres=# \q

# Re-run the schema
psql -U postgres -d transactionbanking_db -f src/main/resources/database-schema.sql
```

### Issue: Failed to Execute SQL Script

**Solution:**
```bash
# Manually connect and execute statements
psql -U postgres -d transactionbanking_db

# Copy-paste the content from database-schema.sql

# Or ensure file path is correct
file src/main/resources/database-schema.sql
```

### Issue: Application Won't Start - Database Connection Error

**Solution:**
1. Verify credentials in `application.properties`
2. Ensure PostgreSQL is running: `brew services list`
3. Check if database exists: `psql -U postgres -l`
4. Check logs for detailed error: `mvn spring-boot:run 2>&1 | tail -20`

### Issue: Maven Build Fails

**Solutions:**
```bash
# Clear Maven cache
mvn clean install -U

# Check Maven version
mvn -version

# Check Java version
java -version

# Ensure JAVA_HOME is set
export JAVA_HOME=/usr/libexec/java_home -d 64 -v 17
```

## Project Structure

```
transactionbanking/
├── pom.xml                          # Maven configuration
├── src/
│   ├── main/
│   │   ├── java/org/isolve/transactionbanking/
│   │   │   ├── controller/          # REST Controllers
│   │   │   ├── dto/                 # Data Transfer Objects
│   │   │   ├── entity/              # JPA Entities
│   │   │   ├── exception/           # Exception Handling
│   │   │   ├── repository/          # DB Repositories & Stored Procedures
│   │   │   ├── service/             # Business Logic
│   │   │   └── TransactionbankingApplication.java
│   │   └── resources/
│   │       ├── application.properties
│   │       └── database-schema.sql  # Database setup script
│   └── test/                        # Test files
├── API_DOCUMENTATION.md             # API Reference
├── SETUP_GUIDE.md                   # This file
├── Transaction_Banking_API.postman_collection.json  # Postman collection
└── README.md                        # Project Overview
```

## Development Workflow

### 1. Code Changes
```bash
# Edit files in the IDE
# Save changes

# Rebuild
mvn clean install

# Restart application
mvn spring-boot:run
```

### 2. Database Changes
If you modify the schema:
```bash
# Drop and recreate database
psql -U postgres -c "DROP DATABASE IF EXISTS transactionbanking_db;"
psql -U postgres -c "CREATE DATABASE transactionbanking_db;"

# Re-run schema
psql -U postgres -d transactionbanking_db -f src/main/resources/database-schema.sql

# Restart application
```

### 3. Testing Changes
```bash
# Test the API with Postman or cURL after changes
curl http://localhost:8080/api/customers
```

## Common Operations

### View Logs
```bash
# Logs are written to logs/application.log
tail -f logs/application.log

# Or grep for specific errors
grep ERROR logs/application.log
```

### View Database State
```bash
# Connect to database
psql -U postgres -d transactionbanking_db

# View customers
SELECT * FROM customers;

# View transactions
SELECT * FROM transactions;

# View logs
SELECT * FROM transaction_log;

# Exit
\q
```

### Reset Database to Initial State
```bash
# Drop and recreate
psql -U postgres -c "DROP DATABASE IF EXISTS transactionbanking_db;"
psql -U postgres -c "CREATE DATABASE transactionbanking_db;"

# Re-run schema
psql -U postgres -d transactionbanking_db -f src/main/resources/database-schema.sql
```

## Next Steps

1. **Review API Documentation**: Open `API_DOCUMENTATION.md`
2. **Import Postman Collection**: `Transaction_Banking_API.postman_collection.json`
3. **Test API Endpoints**: Use provided cURL commands or Postman
4. **Explore Code**: Review the controller, service, and repository layers
5. **Modify & Extend**: Customize for your specific requirements

## Support Resources

- **Spring Boot Documentation**: https://docs.spring.io/spring-boot/
- **PostgreSQL Documentation**: https://www.postgresql.org/docs/
- **JPA/Hibernate Guide**: https://hibernate.org/orm/documentation/
- **Maven Documentation**: https://maven.apache.org/

## Performance Tips

1. **Database Indexes**: Already created for account_number, transaction_date, status
2. **Connection Pooling**: Configured via Spring Boot
3. **Batch Processing**: Can be added for bulk operations
4. **Query Optimization**: Use provided stored procedures for complex operations

## Security Considerations

Currently uses basic PostgreSQL authentication. For production:
- [ ] Implement Spring Security
- [ ] Add JWT authentication
- [ ] Add role-based access control (RBAC)
- [ ] Encrypt sensitive data
- [ ] Add input validation and sanitization
- [ ] Enable CORS restrictions

---

**Last Updated**: May 2, 2024  
**Version**: 1.0.0

