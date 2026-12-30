-- Run this in MySQL Workbench as an administrator.
CREATE DATABASE IF NOT EXISTS mystore CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Create a non-root MySQL account. Replace the example password before running.
CREATE USER IF NOT EXISTS 'mystore'@'localhost' IDENTIFIED BY 'ReplaceWithYourOwnStrongPassword';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
ON mystore.* TO 'mystore'@'localhost';
