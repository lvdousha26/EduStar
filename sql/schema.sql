-- ============================================================
-- EduStar 数据库建表脚本
-- ============================================================

CREATE DATABASE IF NOT EXISTS edu_star
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE edu_star;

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
