CREATE DATABASE leave_management_db;

USE leave_management_db;

SHOW DATABASES;
SHOW TABLES;
SELECT * FROM employees;
SELECT * FROM leave_balances;

USE leave_management_db;

SELECT id, total_days, el_days, lop_days, status
FROM leave_requests
WHERE id = 4;