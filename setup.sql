-- Fresh database for the website. WARNING: deletes your old test data.
DROP DATABASE IF EXISTS scholarship_db;
CREATE DATABASE scholarship_db;
USE scholarship_db;
CREATE TABLE users (user_id INT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(50) NOT NULL UNIQUE,
  password VARCHAR(100) NOT NULL, role ENUM('STUDENT','ADMIN') NOT NULL);
CREATE TABLE students (student_id INT AUTO_INCREMENT PRIMARY KEY, user_id INT NOT NULL UNIQUE,
  full_name VARCHAR(100) NOT NULL, course_level ENUM('Diploma','UG','PG','PHD') NOT NULL, stream VARCHAR(40),
  marks_percent DECIMAL(5,2) NOT NULL, family_income DECIMAL(10,2) NOT NULL,
  st_certificate BOOLEAN NOT NULL DEFAULT FALSE, verified BOOLEAN NOT NULL DEFAULT FALSE,
  email VARCHAR(100), mobile VARCHAR(10), dob DATE, cert_no VARCHAR(30) UNIQUE,
  cert_file MEDIUMTEXT, cert_note VARCHAR(200), FOREIGN KEY (user_id) REFERENCES users(user_id));
CREATE TABLE schemes (scheme_id INT AUTO_INCREMENT PRIMARY KEY, scheme_name VARCHAR(100) NOT NULL,
  stream VARCHAR(40) NOT NULL, course_level ENUM('Diploma','UG','PG','PHD') NOT NULL,
  min_marks DECIMAL(5,2) NOT NULL, max_income DECIMAL(10,2) NOT NULL, amount DECIMAL(10,2) NOT NULL);
CREATE TABLE applications (application_id INT AUTO_INCREMENT PRIMARY KEY, student_id INT NOT NULL,
  scheme_id INT NOT NULL, score DECIMAL(5,2), status ENUM('PENDING','APPROVED','REJECTED') DEFAULT 'PENDING',
  applied_on DATE NOT NULL, remarks VARCHAR(200), UNIQUE (student_id, scheme_id),
  FOREIGN KEY (student_id) REFERENCES students(student_id), FOREIGN KEY (scheme_id) REFERENCES schemes(scheme_id));
INSERT INTO users (username, password, role) VALUES ('admin', 'admin123', 'ADMIN');
-- Sample schemes: every field at every level, with different amounts
INSERT INTO schemes (scheme_name, stream, course_level, min_marks, max_income, amount)
SELECT CONCAT(t.s, ' ', l.lv, ' Scholarship'), t.s, l.lv, t.m, 250000, ROUND(t.a * l.x)
FROM (SELECT 'Arts and Humanities' s, 50 m, 15000 a UNION SELECT 'Science', 55, 20000
 UNION SELECT 'Commerce and Finance', 55, 18000 UNION SELECT 'Management', 60, 25000
 UNION SELECT 'Engineering and Technology', 60, 40000 UNION SELECT 'Medical and AYUSH', 65, 60000
 UNION SELECT 'Paramedical and Allied Health', 55, 30000 UNION SELECT 'Law', 55, 28000
 UNION SELECT 'Agriculture', 55, 27000 UNION SELECT 'Architecture and Design', 60, 35000
 UNION SELECT 'Education', 50, 16000 UNION SELECT 'Hospitality and Media', 50, 22000
 UNION SELECT 'Vocational and Maritime', 45, 12000) t
CROSS JOIN (SELECT 'Diploma' lv, 0.6 x UNION SELECT 'UG', 1 UNION SELECT 'PG', 1.4 UNION SELECT 'PHD', 2.5) l;