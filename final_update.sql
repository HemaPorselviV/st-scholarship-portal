-- Run once, after add_details.sql (keeps your data)
USE scholarship_db;
ALTER TABLE students ADD place VARCHAR(80), ADD father_name VARCHAR(100), ADD father_mobile VARCHAR(10),
  ADD father_job VARCHAR(80), ADD mother_name VARCHAR(100), ADD mother_mobile VARCHAR(10),
  ADD mother_job VARCHAR(80), ADD registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
CREATE TABLE login_log (log_id INT AUTO_INCREMENT PRIMARY KEY, user_id INT NOT NULL,
  login_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY (user_id) REFERENCES users(user_id));
-- SIMULATED government registry (demo data only)
CREATE TABLE govt_registry (cert_no VARCHAR(30) PRIMARY KEY, holder_name VARCHAR(100) NOT NULL, dob DATE NOT NULL);
INSERT INTO govt_registry VALUES ('DEMO-ST-0001','Test Student One','2006-05-10'),
  ('DEMO-ST-0002','Test Student Two','2005-11-22'), ('DEMO-ST-0003','Test Student Three','2007-02-15');
  ALTER TABLE students ADD cgpa DECIMAL(4,2), ADD pincode VARCHAR(6);
