CREATE DATABASE leave_management_db;

USE leave_management_db;

SHOW DATABASES;
SHOW TABLES;
SELECT * FROM employees;
SELECT * FROM leave_balances;
SELECT * from users;

USE leave_management_db;

SELECT id, total_days, el_days, lop_days, status
FROM leave_requests
WHERE id = 4;

SHOW TABLES;

DESCRIBE employees;
describe users;
describe manager_reassignments;
describe leave_requests;
USE leave_management_db;

SHOW CREATE TABLE manager_reassignments;
SHOW CREATE TABLE users;
SHOW CREATE TABLE employees;
SHOW CREATE TABLE leave_balances;
SHOW CREATE TABLE leave_requests;

