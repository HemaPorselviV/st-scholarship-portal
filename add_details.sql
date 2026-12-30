-- Run once, after setup.sql (keeps your data)
USE scholarship_db;
ALTER TABLE students ADD address VARCHAR(200), 
ADD district VARCHAR(60), ADD state VARCHAR(60),
ADD parent_name VARCHAR(100), ADD parent_mobile VARCHAR(10), 
ADD parent_job VARCHAR(60);