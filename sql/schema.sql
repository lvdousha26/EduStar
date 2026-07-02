CREATE DATABASE IF NOT EXISTS edu_star;
USE edu_star;

DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS user_role;
DROP TABLE IF EXISTS user;

CREATE TABLE sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_id BIGINT NOT NULL,
    role_name VARCHAR(64) NOT NULL
);

CREATE TABLE user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL
);

CREATE TABLE user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL,
    password VARCHAR(64) NOT NULL,
    real_name VARCHAR(64),
    phone VARCHAR(64),
    email VARCHAR(64),
    avatar_url VARCHAR(256),
    status INT,
    last_login_time DATETIME,
    create_time DATETIME,
    update_time DATETIME
);