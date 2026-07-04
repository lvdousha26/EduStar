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
    signature VARCHAR(200) COMMENT '个性签名',
    cover_image VARCHAR(500) COMMENT '个人主页背景图URL',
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

-- Banner 轮播图表
-- ============================================================
DROP TABLE IF EXISTS banner;

CREATE TABLE banner (
    id          INT           AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    image_url   VARCHAR(500)  DEFAULT NULL COMMENT '背景图URL',
    title       VARCHAR(100)  NOT NULL COMMENT '主标题',
    subtitle    VARCHAR(255)  DEFAULT NULL COMMENT '副标题',
    button_text VARCHAR(50)   DEFAULT NULL COMMENT 'CTA按钮文字',
    button_link VARCHAR(255)  DEFAULT NULL COMMENT '点击跳转路径',
    bg_color    VARCHAR(20)   DEFAULT NULL COMMENT '背景渐变色（无图片时使用）',
    sort_order  INT           DEFAULT 0 COMMENT '排序序号',
    is_active   TINYINT(1)    DEFAULT 1 COMMENT '是否启用 1=启用 0=停用',
    create_time DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_sort (sort_order),
    INDEX idx_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='首页轮播Banner表';

-- ============================================================
-- 公告表
-- ============================================================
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

-- ============================================================
-- 文件元数据表
-- ============================================================
DROP TABLE IF EXISTS file_metadata;

CREATE TABLE file_metadata (
    id             BIGINT        AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    original_name  VARCHAR(255)  NOT NULL COMMENT '原始文件名',
    stored_name    VARCHAR(128)  NOT NULL COMMENT '存储文件名（UUID）',
    file_type      VARCHAR(128)  DEFAULT NULL COMMENT '文件类型/MIME',
    file_size      BIGINT        DEFAULT NULL COMMENT '文件大小（字节）',
    url            VARCHAR(500)  DEFAULT NULL COMMENT '访问URL',
    uploader_id    INT           DEFAULT NULL COMMENT '上传者用户ID',
    uploader_name  VARCHAR(64)   DEFAULT NULL COMMENT '上传者姓名',
    business_type  VARCHAR(64)   NOT NULL COMMENT '业务类型',
    business_id    VARCHAR(64)   DEFAULT NULL COMMENT '业务关联ID',
    version        INT           DEFAULT 1 COMMENT '版本号',
    deleted        TINYINT(1)    DEFAULT 0 COMMENT '是否删除 0=否 1=是',
    create_time    DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time    DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_business_type (business_type),
    INDEX idx_business_id (business_id),
    INDEX idx_deleted (deleted),
    INDEX idx_uploader_id (uploader_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件元数据表';

-- ============================================================
-- 私信表
-- ============================================================
DROP TABLE IF EXISTS private_message;

CREATE TABLE private_message (
    id          BIGINT        AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    sender_id   INT           NOT NULL COMMENT '发送者ID',
    receiver_id INT           NOT NULL COMMENT '接收者ID',
    content     TEXT          NOT NULL COMMENT '消息内容',
    is_read     TINYINT(1)    DEFAULT 0 COMMENT '是否已读 0=未读 1=已读',
    is_deleted  TINYINT(1)    DEFAULT 0 COMMENT '逻辑删除 0=未删除 1=已删除',
    create_time DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
    INDEX idx_sender_receiver (sender_id, receiver_id),
    INDEX idx_receiver_sender (receiver_id, sender_id),
    CONSTRAINT fk_msg_sender FOREIGN KEY (sender_id) REFERENCES user (id),
    CONSTRAINT fk_msg_receiver FOREIGN KEY (receiver_id) REFERENCES user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='私信消息表';

