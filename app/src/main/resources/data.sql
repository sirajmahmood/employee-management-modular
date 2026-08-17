INSERT INTO departments (name, description, created_at, updated_at) VALUES
('Engineering', 'Builds and maintains the product', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Sales', 'Drives revenue and customer relationships', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('HR', 'Manages people and culture', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Marketing', 'Builds brand and demand', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO employees (first_name, last_name, email, phone, hire_date, salary, status, department_id, created_at, updated_at) VALUES
('Alice', 'Anderson', 'alice.anderson@example.com', '+15551234567', '2021-03-15', 95000.00, 'ACTIVE', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Bob', 'Brown', 'bob.brown@example.com', '+15552345678', '2020-07-01', 82000.00, 'ACTIVE', 2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Carol', 'Chen', 'carol.chen@example.com', '+15553456789', '2022-01-10', 78000.00, 'ACTIVE', 3, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('David', 'Davies', 'david.davies@example.com', '+15554567890', '2019-11-20', 105000.00, 'ON_LEAVE', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Eve', 'Evans', 'eve.evans@example.com', '+15555678901', '2023-05-05', 68000.00, 'ACTIVE', 4, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
