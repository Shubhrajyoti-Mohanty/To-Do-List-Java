CREATE DATABASE IF NOT EXISTS todo_app;
USE todo_app;

CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS tasks (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    title VARCHAR(100) NOT NULL,
    description TEXT,
    deadline DATE,
    status ENUM('pending', 'completed', 'overdue') DEFAULT 'pending',
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Insert a test user (password is 'password' but in a real app should be hashed)
INSERT INTO users (username, password) VALUES ('admin', 'admin');

-- Insert some sample tasks for the admin user
INSERT INTO tasks (user_id, title, description, deadline, status) 
VALUES (1, 'Learn Core Java', 'Study JDBC and HttpServer', '2024-12-31', 'pending');

INSERT INTO tasks (user_id, title, description, deadline, status) 
VALUES (1, 'Submit Project', 'Finalize the To-Do list application', '2023-10-01', 'overdue');
