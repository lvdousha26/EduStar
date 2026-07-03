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

-- ============================================================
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
