CREATE DATABASE IF NOT EXISTS edu_star;
USE edu_star;

DROP TABLE IF EXISTS user_role;
DROP TABLE IF EXISTS user;
DROP TABLE IF EXISTS sys_role;

CREATE TABLE sys_role (
    id INT PRIMARY KEY AUTO_INCREMENT,
    role_name VARCHAR(64) NOT NULL
);

CREATE TABLE user (
    id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL,
    password VARCHAR(64) NOT NULL,
    real_name VARCHAR(64),
    phone VARCHAR(64),
    email VARCHAR(64) UNIQUE,
    major VARCHAR(64),
    subject VARCHAR(64),
    avatar_url VARCHAR(256),
    status INT,
    last_login_time DATETIME,
    create_time DATETIME,
    update_time DATETIME
);

CREATE TABLE user_role (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL UNIQUE,
    role_id INT NOT NULL,
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES user (id),
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES sys_role (id)
);
