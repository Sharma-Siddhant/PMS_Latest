-- Sample data for development and evaluation
-- Passwords: 'password' (BCrypt encoded). For production, use stronger passwords and env-based config.

INSERT INTO users (id, email, password_hash, first_name, last_name) VALUES
(1, 'john.doe@example.com', '$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW', 'John', 'Doe'),
(2, 'jane.smith@example.com', '$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW', 'Jane', 'Smith');

INSERT INTO bank_accounts (user_id, account_number, bank_name, balance, currency) VALUES
(1, 'US12345678901234567890', 'First National Bank', 50000.0000, 'USD'),
(2, 'US98765432109876543210', 'Global Trust Bank', 75000.0000, 'USD');

INSERT INTO stocks (symbol, company_name, exchange) VALUES
('AAPL', 'Apple Inc.', 'NASDAQ'),
('GOOGL', 'Alphabet Inc. (Google)', 'NASDAQ'),
('MSFT', 'Microsoft Corporation', 'NASDAQ'),
('AMZN', 'Amazon.com Inc.', 'NASDAQ'),
('META', 'Meta Platforms Inc.', 'NASDAQ'),
('TSLA', 'Tesla Inc.', 'NASDAQ'),
('NVDA', 'NVIDIA Corporation', 'NASDAQ'),
('JPM', 'JPMorgan Chase & Co.', 'NYSE'),
('V', 'Visa Inc.', 'NYSE'),
('JNJ', 'Johnson & Johnson', 'NYSE');

INSERT INTO portfolios (user_id, name) VALUES
(1, 'John''s Portfolio'),
(2, 'Jane''s Portfolio');

INSERT INTO investments (portfolio_id, stock_id, quantity, buy_price, buy_date) VALUES
(1, 1, 10.000000, 175.5000, '2024-01-15'),
(1, 2, 5.000000, 140.2500, '2024-02-20'),
(1, 3, 8.000000, 380.0000, '2024-03-10'),
(2, 1, 20.000000, 185.0000, '2024-02-01'),
(2, 4, 15.000000, 155.7500, '2024-04-05'),
(2, 6, 25.000000, 245.0000, '2024-01-25');
