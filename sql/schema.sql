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

-- ============================================================
-- AI 助手模块
-- ============================================================

-- 用户表新增 AI 解锁标记
ALTER TABLE `user` ADD COLUMN `ai_unlocked` TINYINT(1) NOT NULL DEFAULT 0 COMMENT 'AI功能是否已解锁：0=未解锁，1=已解锁';

-- AI 付费订单表
DROP TABLE IF EXISTS ai_payment_order;
CREATE TABLE ai_payment_order (
    id          INT            AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    order_no    VARCHAR(32)    NOT NULL UNIQUE COMMENT '订单号',
    user_id     INT            NOT NULL COMMENT '下单学生ID',
    product_name VARCHAR(64)   NOT NULL DEFAULT 'AI助手' COMMENT '商品名称',
    amount      DECIMAL(10,2)  NOT NULL DEFAULT 9.90 COMMENT '金额',
    status      TINYINT(1)     NOT NULL DEFAULT 0 COMMENT '支付状态：0=待支付，1=已支付',
    pay_time    DATETIME       DEFAULT NULL COMMENT '支付时间',
    create_time DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    CONSTRAINT fk_ai_order_user FOREIGN KEY (user_id) REFERENCES user (id),
    INDEX idx_order_no (order_no),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI付费订单表';

-- AI 会话表
DROP TABLE IF EXISTS ai_chat_session;
CREATE TABLE ai_chat_session (
    id          INT            AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    user_id     INT            NOT NULL COMMENT '所属学生ID',
    title       VARCHAR(128)   NOT NULL COMMENT '会话标题',
    is_deleted  TINYINT(1)     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=正常，1=已删除',
    create_time DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    CONSTRAINT fk_ai_session_user FOREIGN KEY (user_id) REFERENCES user (id),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI会话表';

-- AI 消息表
DROP TABLE IF EXISTS ai_chat_message;
CREATE TABLE ai_chat_message (
    id          INT            AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    session_id  INT            NOT NULL COMMENT '所属会话ID',
    role        VARCHAR(16)    NOT NULL COMMENT '角色：user=用户消息，assistant=AI回复',
    content     TEXT           NOT NULL COMMENT '消息内容（Markdown格式）',
    is_deleted  TINYINT(1)     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=正常，1=已删除',
    create_time DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    CONSTRAINT fk_ai_msg_session FOREIGN KEY (session_id) REFERENCES ai_chat_session (id),
    INDEX idx_session_id (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI消息表';
