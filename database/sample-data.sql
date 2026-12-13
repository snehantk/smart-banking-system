-- ============================================================================
-- SMART BANKING & FINANCIAL MANAGEMENT SYSTEM
-- Academic Demo Sample Data (Simulated Accounts & Transactions Only)
-- ============================================================================
-- Demo Credentials:
--   Admin   : admin@smartbank.demo   / Admin@123
--   User 1  : aarav@smartbank.demo   / Demo@123
--   User 2  : priya@smartbank.demo   / Demo@123
-- Note: Passwords below use BCrypt ($2a$10$) hashes.
--       Spring Boot DataInitializer also auto-seeds/verifies demo accounts on startup.
-- ============================================================================

USE smart_banking_db;

INSERT INTO users (id, full_name, email, phone, password, role, created_at) VALUES
(1, 'System Administrator', 'admin@smartbank.demo', '9800000001', '$2a$10$KuOkJaLfiSbBUepmQhWUf.LyvAivTD.rgMKf2TI/ck7lLTc.d2yua', 'ROLE_ADMIN', NOW()),
(2, 'Aarav Sharma', 'aarav@smartbank.demo', '9876543210', '$2a$10$fJ2Ir5YJNLkjvz8tssrobeNrscAT7Dd13rOdIcYNoqEzu..8syEXO', 'ROLE_USER', NOW()),
(3, 'Priya Nair', 'priya@smartbank.demo', '9876543211', '$2a$10$hmc5j1biVsye4m6I5keJuu4Fp958v21EBYZoPkBKqIF95sMG8KLgC', 'ROLE_USER', NOW())
ON DUPLICATE KEY UPDATE email = VALUES(email);

-- Simulated Accounts
INSERT INTO accounts (id, user_id, account_number, account_type, balance, status, created_at) VALUES
(1, 2, 'SB1000245890', 'SAVINGS', 85400.00, 'ACTIVE', NOW()),
(2, 2, 'CR1000245891', 'CURRENT', 32500.00, 'ACTIVE', NOW()),
(3, 3, 'SB1000389120', 'SAVINGS', 64200.00, 'ACTIVE', NOW())
ON DUPLICATE KEY UPDATE account_number = VALUES(account_number);

-- Simulated Banking Transactions
INSERT INTO transactions (sender_account_id, receiver_account_id, transaction_type, amount, description, status, transaction_date) VALUES
(NULL, 1, 'DEPOSIT', 95000.00, 'Simulated Opening Salary Credit (Demo)', 'SUCCESS', DATE_SUB(NOW(), INTERVAL 18 DAY)),
(1, NULL, 'WITHDRAWAL', 4600.00, 'Simulated ATM Cash Withdrawal (Demo)', 'SUCCESS', DATE_SUB(NOW(), INTERVAL 12 DAY)),
(1, 2, 'TRANSFER', 5000.00, 'Internal Savings to Current Transfer (Demo)', 'SUCCESS', DATE_SUB(NOW(), INTERVAL 7 DAY)),
(NULL, 3, 'DEPOSIT', 64200.00, 'Simulated Initial Deposit (Demo)', 'SUCCESS', DATE_SUB(NOW(), INTERVAL 10 DAY));

-- Demo Income Records
INSERT INTO income (user_id, category, amount, description, income_date) VALUES
(2, 'Salary', 75000.00, 'Monthly Software Engineering Salary (Demo)', DATE_FORMAT(CURDATE(), '%Y-%m-01')),
(2, 'Freelancing', 18500.00, 'UI/UX Dashboard Freelance Project (Demo)', DATE_FORMAT(CURDATE(), '%Y-%m-05')),
(2, 'Investments', 4200.00, 'Mutual Fund Dividend Payout (Demo)', DATE_FORMAT(CURDATE(), '%Y-%m-08')),
(3, 'Salary', 62000.00, 'Monthly Product Analyst Salary (Demo)', DATE_FORMAT(CURDATE(), '%Y-%m-01'));

-- Demo Expense Records
INSERT INTO expenses (user_id, category, amount, description, expense_date) VALUES
(2, 'Food', 6400.00, 'Groceries & Dining Out (Demo)', DATE_FORMAT(CURDATE(), '%Y-%m-03')),
(2, 'Bills', 4850.00, 'Electricity, Fiber Internet & Mobile Bill (Demo)', DATE_FORMAT(CURDATE(), '%Y-%m-04')),
(2, 'Transportation', 2900.00, 'Metro Pass & Fuel (Demo)', DATE_FORMAT(CURDATE(), '%Y-%m-06')),
(2, 'Shopping', 7200.00, 'Workstation Accessories (Demo)', DATE_FORMAT(CURDATE(), '%Y-%m-07')),
(2, 'Healthcare', 1800.00, 'Pharmacy & Health Checkup (Demo)', DATE_FORMAT(CURDATE(), '%Y-%m-09')),
(2, 'Education', 3500.00, 'Online Cloud Architecture Course (Demo)', DATE_FORMAT(CURDATE(), '%Y-%m-10')),
(2, 'Entertainment', 1650.00, 'Streaming & Weekend Movie (Demo)', DATE_FORMAT(CURDATE(), '%Y-%m-11'));

-- Demo Monthly Budgets (current month/year)
INSERT INTO budgets (user_id, category, budget_amount, month, year) VALUES
(2, 'Food', 10000.00, MONTH(CURDATE()), YEAR(CURDATE())),
(2, 'Shopping', 8000.00, MONTH(CURDATE()), YEAR(CURDATE())),
(2, 'Bills', 6000.00, MONTH(CURDATE()), YEAR(CURDATE())),
(2, 'Transportation', 4500.00, MONTH(CURDATE()), YEAR(CURDATE())),
(2, 'Entertainment', 3000.00, MONTH(CURDATE()), YEAR(CURDATE()));

-- Demo Savings Goals
INSERT INTO savings_goals (user_id, goal_name, target_amount, saved_amount, target_date, status) VALUES
(2, 'Buy a Laptop', 60000.00, 25000.00, DATE_ADD(CURDATE(), INTERVAL 90 DAY), 'IN_PROGRESS'),
(2, 'Emergency Reserve Fund', 150000.00, 95000.00, DATE_ADD(CURDATE(), INTERVAL 180 DAY), 'IN_PROGRESS'),
(2, 'Certification Exam Fee', 15000.00, 15000.00, DATE_ADD(CURDATE(), INTERVAL 15 DAY), 'COMPLETED');

-- Demo Complaints
INSERT INTO complaints (user_id, subject, description, status, created_at) VALUES
(2, 'Delayed SMS alert on simulated transfer', 'Received the transfer confirmation in dashboard immediately, but simulated SMS notification log appeared late.', 'OPEN', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(3, 'Request to verify account statement export', 'Need clarification on CSV date filter format for last quarter.', 'RESOLVED', DATE_SUB(NOW(), INTERVAL 5 DAY));

-- Demo Activity Logs
INSERT INTO activity_logs (user_id, activity, activity_date) VALUES
(2, 'Logged into SmartBank portal (Demo seed)', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 'Created monthly budget for Food and Shopping', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(1, 'Initialized system demo dataset', NOW());
