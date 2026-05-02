-- Create schema and tables for Transaction Banking System

-- Drop existing objects if they exist
DROP PROCEDURE IF EXISTS usp_ProcessTransaction(VARCHAR, NUMERIC, VARCHAR);
DROP PROCEDURE IF EXISTS usp_GetTransactionsByAccount(VARCHAR);
DROP PROCEDURE IF EXISTS usp_CreateCustomer(VARCHAR, VARCHAR);
DROP PROCEDURE IF EXISTS usp_UpdateCustomer(VARCHAR, VARCHAR, VARCHAR);
DROP PROCEDURE IF EXISTS usp_DeleteCustomer(VARCHAR);
DROP TABLE IF EXISTS transaction_log CASCADE;
DROP TABLE IF EXISTS transactions CASCADE;
DROP TABLE IF EXISTS customers CASCADE;

-- Create Customers Table
CREATE TABLE customers (
    customer_id BIGSERIAL PRIMARY KEY,
    customer_name VARCHAR(100) NOT NULL,
    account_number VARCHAR(20) NOT NULL UNIQUE,
    balance NUMERIC(15, 2) DEFAULT 0.00,
    kyc_status VARCHAR(20) DEFAULT 'Pending' CHECK (kyc_status IN ('Verified', 'Pending')),
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create Transactions Table
CREATE TABLE transactions (
    transaction_id BIGSERIAL PRIMARY KEY,
    account_number VARCHAR(20) NOT NULL REFERENCES customers(account_number),
    amount NUMERIC(15, 2) NOT NULL,
    transaction_type VARCHAR(10) NOT NULL CHECK (transaction_type IN ('Credit', 'Debit')),
    transaction_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) DEFAULT 'Completed'
);

-- Create Transaction_Log Table
CREATE TABLE transaction_log (
    log_id BIGSERIAL PRIMARY KEY,
    account_number VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('Success', 'Failed')),
    remarks VARCHAR(500),
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for better query performance
CREATE INDEX idx_account_number ON customers(account_number);
CREATE INDEX idx_transaction_account ON transactions(account_number);
CREATE INDEX idx_transaction_date ON transactions(transaction_date);
CREATE INDEX idx_log_account ON transaction_log(account_number);
CREATE INDEX idx_log_date ON transaction_log(created_date);

-- Stored Procedure: usp_ProcessTransaction
-- Validates account, KYC status, balance, and daily transaction limits
CREATE OR REPLACE PROCEDURE usp_ProcessTransaction(
    p_account_number VARCHAR,
    p_amount NUMERIC,
    p_transaction_type VARCHAR,
    OUT p_status VARCHAR,
    OUT p_message VARCHAR
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_customer_id BIGINT;
    v_kyc_status VARCHAR;
    v_current_balance NUMERIC;
    v_daily_debit NUMERIC;
    v_transaction_date DATE;
BEGIN
    -- Initialize output variables
    p_status := 'Failed';
    p_message := '';

    -- Get current date
    v_transaction_date := CURRENT_DATE;

    -- Validate account existence
    SELECT customer_id, kyc_status, balance INTO v_customer_id, v_kyc_status, v_current_balance
    FROM customers
    WHERE account_number = p_account_number;

    IF v_customer_id IS NULL THEN
        p_message := 'Account does not exist';
        INSERT INTO transaction_log (account_number, status, remarks)
        VALUES (p_account_number, 'Failed', p_message);
        RETURN;
    END IF;

    -- Validate KYC status for high-value credits
    IF v_kyc_status = 'Pending' AND p_amount > 50000 THEN
        p_message := 'KYC verification required for transactions above 50,000';
        INSERT INTO transaction_log (account_number, status, remarks)
        VALUES (p_account_number, 'Failed', p_message);
        RETURN;
    END IF;

    -- Validate balance for debit transactions
    IF p_transaction_type = 'Debit' AND v_current_balance < p_amount THEN
        p_message := 'Insufficient balance for this transaction';
        INSERT INTO transaction_log (account_number, status, remarks)
        VALUES (p_account_number, 'Failed', p_message);
        RETURN;
    END IF;

    -- Check daily debit limit
    SELECT COALESCE(SUM(amount), 0) INTO v_daily_debit
    FROM transactions
    WHERE account_number = p_account_number
    AND transaction_type = 'Debit'
    AND DATE(transaction_date) = v_transaction_date;

    IF p_transaction_type = 'Debit' AND (v_daily_debit + p_amount) > 100000 THEN
        p_message := 'Daily debit limit exceeded (100,000)';
        INSERT INTO transaction_log (account_number, status, remarks)
        VALUES (p_account_number, 'Failed', p_message);
        RETURN;
    END IF;

    -- Process transaction successfully
    -- Update balance
    IF p_transaction_type = 'Credit' THEN
        UPDATE customers SET balance = balance + p_amount WHERE account_number = p_account_number;
    ELSE -- Debit
        UPDATE customers SET balance = balance - p_amount WHERE account_number = p_account_number;
    END IF;

    -- Insert into transactions table
    INSERT INTO transactions (account_number, amount, transaction_type, status)
    VALUES (p_account_number, p_amount, p_transaction_type, 'Completed');

    -- Log successful transaction
    p_status := 'Success';
    p_message := 'Transaction processed successfully';
    INSERT INTO transaction_log (account_number, status, remarks)
    VALUES (p_account_number, 'Success', p_message);

EXCEPTION WHEN OTHERS THEN
    p_status := 'Failed';
    p_message := 'Error processing transaction: ' || SQLERRM;
    INSERT INTO transaction_log (account_number, status, remarks)
    VALUES (p_account_number, 'Failed', p_message);
END;
$$;

-- Stored Procedure: usp_GetTransactionsByAccount
-- Retrieves all transactions for a specific account
CREATE OR REPLACE FUNCTION usp_GetTransactionsByAccount(p_account_number VARCHAR)
RETURNS TABLE(
    transaction_id BIGINT,
    account_number VARCHAR,
    amount NUMERIC,
    transaction_type VARCHAR,
    transaction_date TIMESTAMP,
    status VARCHAR
)
LANGUAGE plpgsql
AS $$
BEGIN
    RETURN QUERY
    SELECT t.transaction_id, t.account_number, t.amount, t.transaction_type, t.transaction_date, t.status
    FROM transactions t
    WHERE t.account_number = p_account_number
    ORDER BY t.transaction_date DESC;
END;
$$;

-- Stored Procedure: usp_CreateCustomer
-- Creates a new customer with validation
CREATE OR REPLACE PROCEDURE usp_CreateCustomer(
    p_customer_name VARCHAR,
    p_account_number VARCHAR,
    OUT p_customer_id BIGINT,
    OUT p_status VARCHAR,
    OUT p_message VARCHAR
)
LANGUAGE plpgsql
AS $$
BEGIN
    -- Check if account number already exists
    IF EXISTS (SELECT 1 FROM customers WHERE account_number = p_account_number) THEN
        p_status := 'Failed';
        p_message := 'Account number already exists';
        p_customer_id := NULL;
        RETURN;
    END IF;

    -- Insert new customer
    INSERT INTO customers (customer_name, account_number, kyc_status)
    VALUES (p_customer_name, p_account_number, 'Pending')
    RETURNING customer_id INTO p_customer_id;

    p_status := 'Success';
    p_message := 'Customer created successfully';

EXCEPTION WHEN OTHERS THEN
    p_status := 'Failed';
    p_message := 'Error creating customer: ' || SQLERRM;
    p_customer_id := NULL;
END;
$$;

-- Stored Procedure: usp_UpdateCustomer
-- Updates customer information (name and KYC status)
CREATE OR REPLACE PROCEDURE usp_UpdateCustomer(
    p_account_number VARCHAR,
    p_customer_name VARCHAR,
    p_kyc_status VARCHAR,
    OUT p_status VARCHAR,
    OUT p_message VARCHAR
)
LANGUAGE plpgsql
AS $$
BEGIN
    -- Check if account exists
    IF NOT EXISTS (SELECT 1 FROM customers WHERE account_number = p_account_number) THEN
        p_status := 'Failed';
        p_message := 'Account not found';
        RETURN;
    END IF;

    -- Validate KYC status
    IF p_kyc_status IS NOT NULL AND p_kyc_status NOT IN ('Verified', 'Pending') THEN
        p_status := 'Failed';
        p_message := 'Invalid KYC status. Must be Verified or Pending';
        RETURN;
    END IF;

    -- Update customer
    UPDATE customers
    SET
        customer_name = COALESCE(p_customer_name, customer_name),
        kyc_status = COALESCE(p_kyc_status, kyc_status),
        updated_date = CURRENT_TIMESTAMP
    WHERE account_number = p_account_number;

    p_status := 'Success';
    p_message := 'Customer updated successfully';

EXCEPTION WHEN OTHERS THEN
    p_status := 'Failed';
    p_message := 'Error updating customer: ' || SQLERRM;
END;
$$;

-- Stored Procedure: usp_DeleteCustomer
-- Soft delete customer (or restrict if transactions exist)
CREATE OR REPLACE PROCEDURE usp_DeleteCustomer(
    p_account_number VARCHAR,
    OUT p_status VARCHAR,
    OUT p_message VARCHAR
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_transaction_count INT;
BEGIN
    -- Check if account exists
    IF NOT EXISTS (SELECT 1 FROM customers WHERE account_number = p_account_number) THEN
        p_status := 'Failed';
        p_message := 'Account not found';
        RETURN;
    END IF;

    -- Check if there are any transactions (restrict deletion if transactions exist)
    SELECT COUNT(*) INTO v_transaction_count
    FROM transactions
    WHERE account_number = p_account_number;

    IF v_transaction_count > 0 THEN
        p_status := 'Failed';
        p_message := 'Cannot delete customer with existing transactions. Found ' || v_transaction_count || ' transaction(s)';
        RETURN;
    END IF;

    -- Delete customer and related logs
    DELETE FROM transaction_log WHERE account_number = p_account_number;
    DELETE FROM customers WHERE account_number = p_account_number;

    p_status := 'Success';
    p_message := 'Customer deleted successfully';

EXCEPTION WHEN OTHERS THEN
    p_status := 'Failed';
    p_message := 'Error deleting customer: ' || SQLERRM;
END;
$$;

-- Sample data insertion
INSERT INTO customers (customer_name, account_number, balance, kyc_status)
VALUES
    ('John Doe', 'ACC001', 100000.00, 'Verified'),
    ('Jane Smith', 'ACC002', 50000.00, 'Pending');

COMMIT;

