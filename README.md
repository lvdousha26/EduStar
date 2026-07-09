# EduStar - 计算机智慧教育平台

## 项目简介

EduStar 是一个面向计算机专业教育的综合智慧教学平台，采用前后端分离架构，支持教师端（管理端）和学生端两种角色。平台集成了课程管理、班级管理、在线评测（OJ）、闯关学习、AI 辅助教学、论坛交流、算法可视化实验室等核心功能模块。

## 技术栈

| 层 | 技术 | 版本 |
|---|---|---|
| 前端框架 | Vue 3 (Composition API) | 3.5 |
| UI 组件库 | Element Plus | 2.14 |
| 状态管理 | Pinia | 3.0 |
| 路由 | Vue Router | 4.6 |
| 构建工具 | Vite | 8.0 |
| CSS 引擎 | UnoCSS | 66.7 |
| 图表 | ECharts | 5.6 |
| 代码编辑器 | Monaco Editor | 0.55 |
| Markdown | marked + highlight.js | 18.0 + 11.11 |
| 后端框架 | Spring Boot | 3.3.6 |
| ORM | MyBatis-Plus | 3.5.9 |
| 安全 | Spring Security + JWT (jjwt) | 0.12.6 |
| 数据库 | MySQL + Redis | - |
| API 文档 | Knife4j (OpenAPI 3) | 4.5 |
| Excel 处理 | EasyExcel + Apache POI | 4.0 + 5.2 |
| AI | DeepSeek API (deepseek-chat) | - |
| 邮箱 | JavaMail (SMTP / QQ 邮箱) | - |
| 密码加密 | BCrypt | - |

## 项目结构

```
EduStar/
├── backend/                              # Spring Boot 后端
│   ├── pom.xml                           # Maven 配置（Java 21）
│   ├── sandbox/                          # OJ Docker 沙箱镜像构建
│   └── src/main/java/com/cupk/
│       ├── BackendApplication.java       # 启动类
│       ├── config/                       # MybatisPlusConfig, WebConfig
│       ├── common/                       # Result, ErrorCode, GlobalExceptionHandler
│       │   ├── infrastructure/           # Result, PageResult, ErrorCode
│       │   ├── module/                   # EmailClient, EmailVerifyCodeManager
│       │   └── exception/                # BusinessException, DatabaseException
│       ├── security/                     # SecurityConfig, JWT, JwtAuthFilter
│       └── module/                       # 业务模块（按功能分包）
│           ├── auth/                     # 登录/注册/验证码/JWT
│           ├── ai/                       # AI 助手（对话/会话/支付/工具调用）
│           ├── aiscene/                  # AI 算法场景生成
│           ├── announcement/             # 校园公告
│           ├── banner/                   # 首页 Banner
│           ├── challenge/                # 闯关题库（章节/关卡/习题）
│           ├── classes/                  # 班级管理
│           ├── course/                   # 课程管理
│           ├── dashboard/                # 数据面板
│           ├── file/                     # 文件上传/元数据
│           ├── forum/                    # 学习论坛（帖子/评论/点赞）
│           ├── homework/                 # 作业管理
│           ├── message/                  # 私信消息
│           ├── oj/                       # 在线评测（题目/判题/沙箱）
│           ├── role/                     # 角色管理
│           ├── scene/                    # 算法场景文件
│           ├── user/                     # 用户实体/服务
│           └── usercenter/               # 个人中心
├── frontend/                             # Vue 3 前端
│   ├── package.json                      # 依赖配置（Node >= 22）
│   ├── vite.config.js                    # Vite 配置
│   └── src/
│       ├── App.vue                       # 根组件
│       ├── main.js                       # 入口（Pinia + Router + Element Plus）
│       ├── router/index.js               # 路由（admin/student 分离 + 导航守卫）
│       ├── stores/                       # Pinia 状态管理
│       ├── admin/                        # 教师端
│       │   ├── layouts/AdminLayout.vue   # 管理端布局
│       │   └── views/                    # 各功能页面
│       ├── student/                      # 学生端
│       │   ├── layouts/StudentLayout.vue # 学生端布局
│       │   ├── components/               # 学生端组件
│       │   └── views/                    # 各功能页面
│       └── shared/                       # 共用资源
│           ├── components/               # 共用组件（CourseCard, GlassCard, StatCard, AI面板等）
│           ├── composables/              # 组合式函数
│           ├── utils/                    # 工具函数（auth, request, sse, monaco-setup）
│           └── styles/                   # 全局样式
├── sql/                                  # 数据库脚本
│   ├── schema.sql                        # 建表语句
│   └── data.sql                          # 种子数据
└── docs/                                 # 项目文档
    ├── 功能.md                           # 功能需求文档
    ├── 功能详细报告.md                    # 功能实现对照报告
    ├── 系统设计文档.md
    ├── 数据库设计文档.md
    ├── 接口文档.md
    └── 项目结构.md
```

## 核心功能清单

### 教师端（管理端）

| 模块 | 功能点 |
|------|--------|
| 登录注册 | 图形验证码、邮箱验证码注册、JWT 双 token、BCrypt 密码加密 |
| 数据面板 | 统计卡片、ECharts 可视化（月度新增/DAU/付费占比/班级分布）、最近 AI 订单、快捷入口 |
| 班级管理 | 班级 CRUD、邀请码生成、学生加入/移除、成员列表 |
| 课程管理 | 课程 CRUD、上下架切换、关键词搜索、封面图上传、章节管理、视频上传 |
| OJ 管理 | 题目 CRUD、Special Judge 支持、Docker 沙箱判题/本地回退 |
| 作业管理 | 作业 CRUD、关联班级、截止时间设置、作业批改打分 |
| Banner 管理 | Banner CRUD、标题搜索、启用/停用切换、图片上传、排序 |
| 闯关题库 | 章节 CRUD、关卡 CRUD、习题 CRUD（单选/填空） |
| 公告管理 | 公告 CRUD、发布/下架切换、搜索 |
| 订单管理 | AI 订单查询 |
| 论坛管理 | 帖子删除/查询/置顶 |
| AI 助手 | 会话管理、语音输入、SSE 流式输出、自然语言操作业务 |

### 学生端

| 模块 | 功能点 |
|------|--------|
| 首页 | Banner 轮播、闯关金币、连续学习天数、推荐课程、学习热力图 |
| 课程中心 | 课程列表/搜索/分类、视频在线流播 |
| 班级加入 | 邀请码加入班级 |
| 闯关学习 | 关卡地图、答题、通关结算、AI 答疑 |
| 算法实验室 | DeepSeek 生成 JS 场景、Canvas 画布、预制数据结构、代码面板、播放控制 |
| 在线评测 | 题目列表、在线 IDE（Monaco Editor）、代码提交判题 |
| 消息中心 | 联系人列表、用户搜索、收发消息 |
| 作业中心 | 查看作业、提交作业、查看批改结果 |
| 校园公告 | 公告列表/详情 |
| 学习论坛 | 分区发帖、楼中楼评论、Markdown 渲染 |
| 学习数据 | 学习热力图 |
| AI 订单 | Mock 支付 9.9 元解锁 AI 功能 |
| AI 助手 | 会话管理、划词提问、闯关提示、语音输入、SSE 流式输出、页面跳转、学习分析、生涯规划 |
| 个人中心 | 头像/背景图上传、修改密码、音乐播放器、学习动态 |

## 快速开始

### 环境要求

- JDK 21+
- Node.js 22+
- MySQL 8.0+
- Redis
- Docker（可选，用于 OJ 安全沙箱）

### 数据库初始化

```bash
# 1. 创建数据库
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS edu_star DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;"

# 2. 导入建表语句
mysql -u root -p edu_star < sql/schema.sql

# 3. 导入种子数据
mysql -u root -p edu_star < sql/data.sql
```

### 后端启动

```bash
cd backend

# 配置数据源：复制 application-example.yml 为 application.yml
cp src/main/resources/application-example.yml src/main/resources/application.yml
# 编辑 application.yml，填入实际 MySQL、Redis、JWT、DeepSeek API Key 配置

# 启动
./mvnw spring-boot:run
# 后端运行在 http://localhost:8080
# API 文档：http://localhost:8080/doc.html
```

### 前端启动

```bash
cd frontend
npm install
npm run dev
# 前端运行在 http://localhost:5173
# 开发模式下自动注入 mock token，跳过登录页直接进入系统
```

### OJ Docker 沙箱（可选）

如需 OJ 代码评测的安全隔离，需要构建沙箱镜像：

```bash
cd backend/sandbox
./build-image.sh
```

## 角色权限说明

| 角色 | 角色码 | 访问路径 | 权限范围 |
|------|--------|----------|----------|
| 教师（管理员） | `TEACHER` | `/admin/*` | 所有管理功能（`/api/admin/**`） |
| 学生 | `STUDENT` | `/student/*` | 学习功能（需登录的任意请求） |

- 教师可以自助注册（无需管理员审批）
- 学生通过邮箱验证码注册
- 后端通过 Spring Security 的 `hasRole('TEACHER')` 控制管理端接口访问
- 前端路由守卫根据 Pinia auth store 中的角色信息进行页面级权限控制
- 开发模式下自动注入 dev-mock-token，拥有所有角色权限，便于调试

## 种子账号

| 用户名 | 密码 | 角色 |
|--------|------|------|
| `teacher_admin` | `123456` | 教师（管理员） |
| `teacher_zhang` | `123456` | 教师 |
| `teacher_chen` | `123456` | 教师 |
| `teacher_liu` | `123456` | 教师 |
| `student_li` | `123456` | 学生 |
| `student_wang` | `123456` | 学生 |
| ... 共 31 个学生账号 | `123456` | 学生 |

## API 文档入口

启动后端后访问：**http://localhost:8080/doc.html**（Knife4j / OpenAPI 3）

## 分支规范

| 分支 | 用途 | 保护 |
|------|------|------|
| `main` | 正式版本 | 受保护 |
| `develop` | 开发集成分支 | 受保护 |
| `feature/(backend|frontend|project)-<描述>` | 个人功能分支 | 无 |

- Commit 格式：`类型(scope): 描述`，scope 为 `backend`/`frontend`/`project`
- 禁止直接向 `develop` 或 `main` 推送
- 合并方向：feature → develop（需 PR + 审核）→ main
- 禁止提交 `application.yml`（含密钥）、上传文件、日志文件
