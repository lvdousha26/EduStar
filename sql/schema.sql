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
    email VARCHAR(64),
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

CREATE TABLE announcement (
    id INT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(256) NOT NULL COMMENT '公告标题',
    content TEXT NOT NULL COMMENT '公告正文',
    publisher_id INT NOT NULL COMMENT '发布人ID',
    scope VARCHAR(16) NOT NULL DEFAULT 'ALL' COMMENT '范围：ALL=全校, CLASS=班级',
    class_id INT DEFAULT NULL COMMENT '班级ID（scope=CLASS时必填）',
    status INT NOT NULL DEFAULT 0 COMMENT '状态：1=已发布, 0=草稿',
    is_deleted INT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除, 1=已删除',
    create_time DATETIME COMMENT '创建时间',
    update_time DATETIME COMMENT '更新时间',
    CONSTRAINT fk_announcement_publisher FOREIGN KEY (publisher_id) REFERENCES user (id)
);
