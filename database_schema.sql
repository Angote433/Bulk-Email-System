CREATE DATABASE IF NOT EXISTS bulkemail_test;

USE bulkemail_test;

-- Recipients table
CREATE TABLE IF NOT EXISTS recipients (
    id INT PRIMARY KEY AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL UNIQUE,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    phone_number VARCHAR(20),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_email (email),
    INDEX idx_active (is_active)
);

-- Transactions table (optional, for batch processing)
CREATE TABLE IF NOT EXISTS transactions (
    id INT PRIMARY KEY AUTO_INCREMENT,
    transaction_id VARCHAR(50) NOT NULL UNIQUE,
    recipient_id INT NOT NULL,
    batch_id VARCHAR(50),
    amount DECIMAL(10, 2) NOT NULL,
    status VARCHAR(20) DEFAULT 'PENDING',
    payment_date DATE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (recipient_id) REFERENCES recipients(id),
    INDEX idx_batch_id (batch_id),
    INDEX idx_status (status)
);

-- Email logs table (IMPORTANT - tracks all sent emails)
CREATE TABLE IF NOT EXISTS email_logs (
    id INT PRIMARY KEY AUTO_INCREMENT,
    recipient_email VARCHAR(255) NOT NULL,
    subject VARCHAR(500),
    status VARCHAR(20) DEFAULT 'SUCCESS',
    error_message TEXT,
    sent_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_recipient_email (recipient_email),
    INDEX idx_sent_at (sent_at),
    INDEX idx_status (status)
);

-- Insert test data

('test1@example.com', 'John', 'Doe', '+1234567890', TRUE),
('test2@example.com'INSERT INTO recipients (email, first_name, last_name, phone_number, is_active) VALUES, 'Jane', 'Smith', '+1234567891', TRUE),
('test3@example.com', 'Bob', 'Johnson', '+1234567892', TRUE);

-- Verify data inserted
SELECT 'Database setup complete!' as Status;
SELECT * FROM recipients;