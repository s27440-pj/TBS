CREATE TABLE users (
                       id INT AUTO_INCREMENT PRIMARY KEY,
                       username VARCHAR(50) NOT NULL,
                       password VARCHAR(50) NOT NULL,
                       role VARCHAR(20) NOT NULL
);

CREATE TABLE rabbits (
                         id INT AUTO_INCREMENT PRIMARY KEY,
                         name VARCHAR(100) NOT NULL,
                         breed VARCHAR(100) NOT NULL,
                         health_notes VARCHAR(500)
);

CREATE TABLE suggestions (
                             id INT AUTO_INCREMENT PRIMARY KEY,
                             rabbit_id INT NOT NULL,
                             author_id INT NOT NULL,
                             content VARCHAR(1000) NOT NULL
);