CREATE DATABASE IF NOT EXISTS edu_star;
USE edu_star;

SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- 先统一 DROP（子表在前，避免外键报错）
-- ============================================================
DROP TABLE IF EXISTS oj_submission;
DROP TABLE IF EXISTS oj_test_case;
DROP TABLE IF EXISTS oj_problem;
DROP TABLE IF EXISTS forum_comment;
DROP TABLE IF EXISTS forum_post;
DROP TABLE IF EXISTS user_like_record;
DROP TABLE IF EXISTS ai_scene_message;
DROP TABLE IF EXISTS ai_scene_session;
DROP TABLE IF EXISTS ai_chat_message;
DROP TABLE IF EXISTS ai_chat_session;
DROP TABLE IF EXISTS ai_payment_order;
DROP TABLE IF EXISTS private_message;
DROP TABLE IF EXISTS user_level_progress;
DROP TABLE IF EXISTS level_question;
DROP TABLE IF EXISTS course_level;
DROP TABLE IF EXISTS course_chapter;
DROP TABLE IF EXISTS homework_submission;
DROP TABLE IF EXISTS homework;
DROP TABLE IF EXISTS user_class;
DROP TABLE IF EXISTS class;
DROP TABLE IF EXISTS course;
DROP TABLE IF EXISTS user_asset;
DROP TABLE IF EXISTS announcement;
DROP TABLE IF EXISTS file_metadata;
DROP TABLE IF EXISTS banner;
DROP TABLE IF EXISTS scene_file;
DROP TABLE IF EXISTS user_role;
DROP TABLE IF EXISTS user;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS user_favorite;
DROP TABLE IF EXISTS user_view_history;

-- ============================================================
-- 基础表
-- ============================================================

CREATE TABLE sys_role (
    id        INT         AUTO_INCREMENT PRIMARY KEY,
    role_name VARCHAR(64) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统角色表';

CREATE TABLE user (
    id              INT          AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(64)  NOT NULL,
    password        VARCHAR(64)  NOT NULL,
    real_name       VARCHAR(64),
    phone           VARCHAR(64),
    email           VARCHAR(64)  UNIQUE,
    major           VARCHAR(64),
    subject         VARCHAR(64),
    avatar_url      VARCHAR(256),
    signature       VARCHAR(200) COMMENT '个性签名',
    cover_image     VARCHAR(500) COMMENT '个人主页背景图URL',
    ai_unlocked     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT 'AI功能是否已解锁：0=未解锁，1=已解锁',
    status          INT,
    last_login_time DATETIME,
    create_time     DATETIME,
    update_time     DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE user_role (
    id      INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    role_id INT NOT NULL,
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES user (id),
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES sys_role (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- ============================================================
-- AI 助手模块
-- ============================================================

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

-- ============================================================
-- Banner 轮播图表
-- ============================================================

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
-- 论坛表
-- ============================================================

CREATE TABLE forum_post (
    id            BIGINT        AUTO_INCREMENT PRIMARY KEY COMMENT '帖子ID',
    title         VARCHAR(128)  NOT NULL COMMENT '标题',
    content       TEXT          NOT NULL COMMENT 'Markdown正文',
    author_id     INT           NOT NULL COMMENT '作者用户ID',
    category      VARCHAR(32)   NOT NULL DEFAULT 'general' COMMENT '分类：general/study/share/question',
    is_pinned     TINYINT(1)    DEFAULT 0 COMMENT '教师置顶 1=置顶',
    is_deleted    TINYINT(1)    DEFAULT 0 COMMENT '逻辑删除 1=已删除',
    like_count    INT           DEFAULT 0 COMMENT '点赞数',
    comment_count INT           DEFAULT 0 COMMENT '评论总数',
    view_count    INT           DEFAULT 0 COMMENT '浏览次数',
    create_time   DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_forum_post_author (author_id),
    INDEX idx_forum_post_category (category),
    INDEX idx_forum_post_pinned (is_pinned),
    INDEX idx_forum_post_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='论坛帖子表';

CREATE TABLE forum_comment (
    id               BIGINT        AUTO_INCREMENT PRIMARY KEY COMMENT '评论ID',
    post_id          BIGINT        NOT NULL COMMENT '所属帖子ID',
    parent_id        BIGINT        DEFAULT NULL COMMENT '父评论ID（NULL=顶层评论）',
    reply_to_user_id INT           DEFAULT NULL COMMENT '回复目标用户ID',
    author_id        INT           NOT NULL COMMENT '评论者用户ID',
    content          TEXT          NOT NULL COMMENT 'Markdown正文',
    is_deleted       TINYINT(1)    DEFAULT 0 COMMENT '逻辑删除 1=已删除',
    like_count       INT           DEFAULT 0 COMMENT '点赞数',
    create_time      DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_forum_comment_post (post_id),
    INDEX idx_forum_comment_parent (parent_id),
    INDEX idx_forum_comment_author (author_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='论坛评论表（楼中楼）';

CREATE TABLE user_like_record (
    id          BIGINT        AUTO_INCREMENT PRIMARY KEY COMMENT 'ID',
    user_id     INT           NOT NULL COMMENT '点赞用户ID',
    target_type VARCHAR(16)   NOT NULL COMMENT '目标类型：post/comment',
    target_id   BIGINT        NOT NULL COMMENT '帖子或评论ID',
    create_time DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_user_like (user_id, target_type, target_id),
    INDEX idx_user_like_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户点赞记录表';

-- ============================================================
-- 课程模块
-- ============================================================

CREATE TABLE course (
    id            INT           AUTO_INCREMENT PRIMARY KEY COMMENT '课程ID',
    name          VARCHAR(128)  NOT NULL COMMENT '课程名称',
    teacher_id    INT           NOT NULL COMMENT '授课教师ID',
    description   TEXT          DEFAULT NULL COMMENT '课程介绍',
    credits       INT           DEFAULT 0 COMMENT '学分',
    hours         INT           DEFAULT 0 COMMENT '课时',
    tags          VARCHAR(256)  DEFAULT NULL COMMENT '课程标签（逗号分隔）',
    cover_image   VARCHAR(500)  DEFAULT NULL COMMENT '封面图URL',
    status        TINYINT(1)    DEFAULT 1 COMMENT '上下架状态 1=上架 0=下架',
    student_count INT           DEFAULT 0 COMMENT '学习人数',
    rating        DECIMAL(2,1)  DEFAULT 0.0 COMMENT '评分',
    create_time   DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    CONSTRAINT fk_course_teacher FOREIGN KEY (teacher_id) REFERENCES user (id),
    INDEX idx_course_teacher (teacher_id),
    INDEX idx_course_status (status),
    INDEX idx_course_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程表';

-- ============================================================
-- 闯关学习模块
-- ============================================================

CREATE TABLE course_chapter (
    id INT PRIMARY KEY AUTO_INCREMENT,
    course_id INT NOT NULL COMMENT '所属课程ID',
    chapter_name VARCHAR(100) NOT NULL COMMENT '章节名称',
    sort_order INT DEFAULT 0,
    content TEXT DEFAULT NULL COMMENT '章节文字内容',
    video_url VARCHAR(500) DEFAULT NULL COMMENT '章节视频URL',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_course (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程章节表';

CREATE TABLE course_level (
    id INT PRIMARY KEY AUTO_INCREMENT,
    chapter_id INT NOT NULL COMMENT '所属章节ID',
    level_name VARCHAR(100) NOT NULL COMMENT '关卡名称',
    sort_order INT DEFAULT 0,
    prerequisite_level_id INT DEFAULT NULL COMMENT '前置关卡ID',
    required_stars INT DEFAULT 1 COMMENT '解锁所需星级',
    coin_reward INT DEFAULT 0 COMMENT '通关金币奖励',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_chapter (chapter_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='关卡表';

CREATE TABLE level_question (
    id INT PRIMARY KEY AUTO_INCREMENT,
    level_id INT NOT NULL COMMENT '所属关卡ID',
    question_type VARCHAR(16) NOT NULL COMMENT '题型: SINGLE_CHOICE/FILL_BLANK',
    stem TEXT NOT NULL COMMENT '题干',
    option_a VARCHAR(255) DEFAULT NULL,
    option_b VARCHAR(255) DEFAULT NULL,
    option_c VARCHAR(255) DEFAULT NULL,
    option_d VARCHAR(255) DEFAULT NULL,
    correct_answer VARCHAR(500) NOT NULL COMMENT '正确答案',
    explanation TEXT DEFAULT NULL COMMENT '答案解析',
    sort_order INT DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_level (level_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='习题表';

CREATE TABLE user_level_progress (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL COMMENT '学生ID',
    level_id INT NOT NULL COMMENT '关卡ID',
    stars INT DEFAULT 0 COMMENT '获得星级',
    is_completed TINYINT(1) DEFAULT 0 COMMENT '是否通关',
    attempt_count INT DEFAULT 0 COMMENT '尝试次数',
    completion_time DATETIME DEFAULT NULL COMMENT '通关时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_level (user_id, level_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生闯关进度表';

CREATE TABLE user_asset (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL UNIQUE COMMENT '学生ID',
    total_coins INT DEFAULT 0 COMMENT '累计金币',
    continuous_days INT DEFAULT 0 COMMENT '当前连续学习天数',
    max_continuous_days INT DEFAULT 0 COMMENT '最大连续学习天数',
    total_levels_passed INT DEFAULT 0 COMMENT '通关总关卡数',
    total_stars INT DEFAULT 0 COMMENT '累计总星级',
    last_checkin_date DATE DEFAULT NULL COMMENT '最近打卡日期',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生资产表';

-- ============================================================
-- 私信表
-- ============================================================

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

-- ============================================================
-- 算法场景 JS 文件管理表
-- ============================================================

CREATE TABLE scene_file (
    id           BIGINT       AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    file_name    VARCHAR(255) NOT NULL COMMENT '显示文件名（如 bubble-sort.scene.js）',
    stored_name  VARCHAR(128) NOT NULL COMMENT '存储文件名',
    file_size    BIGINT       DEFAULT 0 COMMENT '文件大小（字节）',
    file_url     VARCHAR(500) COMMENT 'JS 文件访问 URL',
    scene_group  VARCHAR(100) COMMENT '场景分组（从 meta.group 解析）',
    scene_id     VARCHAR(100) COMMENT '场景唯一标识（从 meta.id 解析）',
    scene_name   VARCHAR(200) COMMENT '场景名称（从 meta.name 解析）',
    hint         VARCHAR(500) COMMENT '提示文字（从 meta.hint 解析）',
    input_type   VARCHAR(50)  COMMENT '输入类型（从 meta.input.type 解析）',
    input_config TEXT         COMMENT '输入配置 JSON（从 meta.input 解析的完整 input 对象）',
    status       TINYINT(1)   DEFAULT 1 COMMENT '状态：1=启用 0=禁用',
    deleted      TINYINT(1)   DEFAULT 0 COMMENT '逻辑删除：0=未删除 1=已删除',
    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_stored_name (stored_name),
    INDEX idx_scene_group (scene_group),
    INDEX idx_scene_id (scene_id),
    INDEX idx_status (status),
    INDEX idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='算法场景 JS 文件表';

-- ============================================================
-- AI 场景创作（独立于通用 AI 聊天）
-- ============================================================

CREATE TABLE ai_scene_session (
    id                      BIGINT       AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    user_id                 INT          NOT NULL COMMENT '所属用户ID',
    title                   VARCHAR(128) NOT NULL COMMENT '会话标题',
    status                  TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0=编辑中 1=已发布',
    draft_version           INT          NOT NULL DEFAULT 1 COMMENT '草稿版本号（每次 write_draft 递增）',
    published_scene_file_id BIGINT       DEFAULT NULL COMMENT '发布后关联 scene_file.id',
    is_deleted              TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=正常 1=已删除',
    create_time             DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time             DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_deleted (is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI场景创作会话表';

CREATE TABLE ai_scene_message (
    id              BIGINT       AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    session_id      BIGINT       NOT NULL COMMENT '所属会话ID',
    role            VARCHAR(16)  NOT NULL COMMENT '角色：user/assistant/tool',
    content         MEDIUMTEXT   NOT NULL COMMENT '消息内容',
    tool_call_id    VARCHAR(64)  DEFAULT NULL COMMENT 'tool 角色对应的 call id',
    tool_name       VARCHAR(64)  DEFAULT NULL COMMENT 'tool 名称（便于展示）',
    tool_calls_json TEXT         DEFAULT NULL COMMENT 'assistant 发起的 tool_calls JSON',
    is_deleted      TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=正常 1=已删除',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_session_id (session_id),
    INDEX idx_deleted (is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI场景创作消息表';

-- ============================================================
-- 作业管理模块
-- ============================================================

CREATE TABLE homework (
    id          INT           AUTO_INCREMENT PRIMARY KEY COMMENT '作业ID',
    title       VARCHAR(128)  NOT NULL COMMENT '作业标题',
    content     TEXT          NOT NULL COMMENT '作业内容',
    class_id    INT           DEFAULT NULL COMMENT '所属班级ID（班级模块未实现前允许为空）',
    teacher_id  INT           NOT NULL COMMENT '发布教师ID',
    deadline    DATETIME      NOT NULL COMMENT '截止时间',
    create_time DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    CONSTRAINT fk_homework_teacher FOREIGN KEY (teacher_id) REFERENCES user (id),
    INDEX idx_homework_class (class_id),
    INDEX idx_homework_teacher (teacher_id),
    INDEX idx_homework_deadline (deadline)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='作业表';

CREATE TABLE homework_submission (
    id          BIGINT        AUTO_INCREMENT PRIMARY KEY COMMENT '提交ID',
    homework_id INT           NOT NULL COMMENT '所属作业ID',
    student_id  INT           NOT NULL COMMENT '提交学生ID',
    content     TEXT          COMMENT '提交内容',
    score       INT           DEFAULT NULL COMMENT '教师评分(0-100)',
    comment     VARCHAR(500)  DEFAULT NULL COMMENT '教师评语',
    submit_time DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    grade_time  DATETIME      DEFAULT NULL COMMENT '批改时间',
    UNIQUE KEY uk_homework_student (homework_id, student_id),
    INDEX idx_submission_homework (homework_id),
    INDEX idx_submission_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='作业提交表';

-- ============================================================
-- 在线评测模块（OJ）
-- ============================================================

CREATE TABLE oj_problem (
    id               INT           AUTO_INCREMENT PRIMARY KEY COMMENT '题目ID',
    title            VARCHAR(128)  NOT NULL COMMENT '题目标题',
    description      TEXT          NOT NULL COMMENT '题目描述（Markdown）',
    input_description  TEXT        DEFAULT NULL COMMENT '输入格式说明',
    output_description TEXT        DEFAULT NULL COMMENT '输出格式说明',
    hint             TEXT          DEFAULT NULL COMMENT '提示',
    source           VARCHAR(256)  DEFAULT NULL COMMENT '题目来源/出处',
    difficulty       VARCHAR(16)   NOT NULL DEFAULT 'MEDIUM' COMMENT '难度：EASY/MEDIUM/HARD',
    tags             VARCHAR(256)  DEFAULT NULL COMMENT '标签（逗号分隔）',
    time_limit_ms    INT           NOT NULL DEFAULT 1000 COMMENT '时间限制（毫秒）',
    memory_limit_kb  INT           NOT NULL DEFAULT 262144 COMMENT '内存限制（KB，默认256MB）',
    judge_mode       VARCHAR(16)   NOT NULL DEFAULT 'EXACT' COMMENT '判题模式：EXACT/SPJ',
    spj_source       TEXT          DEFAULT NULL COMMENT 'Special Judge 源代码（judge_mode=SPJ时）',
    is_public        TINYINT(1)    NOT NULL DEFAULT 1 COMMENT '是否公开：1=公开 0=隐藏',
    teacher_id       INT           NOT NULL COMMENT '出题教师ID',
    submit_count     INT           DEFAULT 0 COMMENT '提交总次数',
    accept_count     INT           DEFAULT 0 COMMENT '通过总次数',
    create_time      DATETIME      DEFAULT CURRENT_TIMESTAMP,
    update_time      DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_oj_problem_teacher FOREIGN KEY (teacher_id) REFERENCES user (id),
    INDEX idx_oj_problem_difficulty (difficulty),
    INDEX idx_oj_problem_teacher (teacher_id),
    INDEX idx_oj_problem_public (is_public)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OJ编程题目表';

CREATE TABLE oj_test_case (
    id              INT           AUTO_INCREMENT PRIMARY KEY COMMENT '测试点ID',
    problem_id      INT           NOT NULL COMMENT '所属题目ID',
    input_data      TEXT          NOT NULL COMMENT '输入数据',
    expected_output TEXT          NOT NULL COMMENT '期望输出',
    is_sample       TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '是否样例：1=样例（学生可见） 0=隐藏',
    sort_order      INT           DEFAULT 0 COMMENT '排序',
    create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_oj_test_case_problem FOREIGN KEY (problem_id) REFERENCES oj_problem (id) ON DELETE CASCADE,
    INDEX idx_oj_test_case_problem (problem_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OJ测试用例表';

CREATE TABLE oj_submission (
    id             BIGINT        AUTO_INCREMENT PRIMARY KEY COMMENT '提交ID',
    problem_id     INT           NOT NULL COMMENT '题目ID',
    student_id     INT           NOT NULL COMMENT '学生ID',
    source_code    TEXT          NOT NULL COMMENT '提交源代码',
    language       VARCHAR(16)   NOT NULL DEFAULT 'CPP' COMMENT '语言：C/CPP',
    status         VARCHAR(24)   NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/COMPILING/JUDGING/AC/WA/TLE/MLE/RE/CE',
    time_used_ms   INT           DEFAULT NULL COMMENT '运行耗时（毫秒）',
    memory_used_kb INT           DEFAULT NULL COMMENT '运行内存（KB）',
    score          INT           DEFAULT 0 COMMENT '得分（0-100）',
    compile_error  TEXT          DEFAULT NULL COMMENT '编译错误信息',
    judge_result   JSON          DEFAULT NULL COMMENT '判题详情JSON：[{id,status,time,memory}]',
    submit_time    DATETIME      DEFAULT CURRENT_TIMESTAMP,
    judge_time     DATETIME      DEFAULT NULL COMMENT '判题完成时间',
    CONSTRAINT fk_oj_submission_problem FOREIGN KEY (problem_id) REFERENCES oj_problem (id),
    CONSTRAINT fk_oj_submission_student FOREIGN KEY (student_id) REFERENCES user (id),
    INDEX idx_oj_submission_problem (problem_id),
    INDEX idx_oj_submission_student (student_id),
    INDEX idx_oj_submission_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OJ提交记录表';

-- ============================================================
-- 班级管理模块
-- ============================================================

CREATE TABLE class (
    id          INT           AUTO_INCREMENT PRIMARY KEY COMMENT '班级ID',
    course_id   INT           NOT NULL COMMENT '所属课程ID',
    teacher_id  INT           NOT NULL COMMENT '教师ID',
    class_name  VARCHAR(128)  NOT NULL COMMENT '班级名称',
    invite_code VARCHAR(6)    NOT NULL UNIQUE COMMENT '6位邀请码',
    create_time DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    CONSTRAINT fk_class_course FOREIGN KEY (course_id) REFERENCES course (id),
    CONSTRAINT fk_class_teacher FOREIGN KEY (teacher_id) REFERENCES user (id),
    INDEX idx_class_invite_code (invite_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='班级表';

CREATE TABLE user_class (
    id        INT       AUTO_INCREMENT PRIMARY KEY COMMENT 'ID',
    user_id   INT       NOT NULL COMMENT '学生ID',
    class_id  INT       NOT NULL COMMENT '班级ID',
    join_time DATETIME  DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    UNIQUE KEY uk_user_class (user_id, class_id),
    CONSTRAINT fk_uc_user FOREIGN KEY (user_id) REFERENCES user (id),
    CONSTRAINT fk_uc_class FOREIGN KEY (class_id) REFERENCES class (id),
    INDEX idx_uc_user (user_id),
    INDEX idx_uc_class (class_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生班级关联表';

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 收藏与浏览表
-- ============================================================
CREATE TABLE user_favorite (
    id          BIGINT         AUTO_INCREMENT PRIMARY KEY COMMENT 'ID',
    user_id     INT NOT NULL   COMMENT '用户ID',
    target_type VARCHAR(16) NOT NULL COMMENT '目标类型',
    target_id   BIGINT NOT NULL COMMENT '目标ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_user_favorite (user_id, target_type, target_id),
    INDEX idx_user_favorite_target (target_type, target_id),
    INDEX idx_user_favorite_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户收藏表';

CREATE TABLE user_view_history (
    id          BIGINT         AUTO_INCREMENT PRIMARY KEY COMMENT 'ID',
    user_id     INT NOT NULL   COMMENT '用户ID',
    target_type VARCHAR(16) NOT NULL COMMENT '目标类型',
    target_id   BIGINT NOT NULL COMMENT '目标ID',
    view_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '浏览时间',
    INDEX idx_user_view_target (target_type, target_id),
    INDEX idx_user_view_user_time (user_id, view_time),
    INDEX idx_user_view_dedupe (user_id, target_type, target_id, view_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户浏览记录表';