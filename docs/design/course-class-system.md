# 课程班级系统设计文档

> 2026-07-07 | EduStar 计算机智慧教育平台
> 覆盖模块: course / classes / challenge / homework

---

## 一、设计概述

### 目标

课程班级系统是 EduStar 的核心教学模块，承载课程管理、教学班级、闯关练习、作业布置与批改四大业务。系统需支持：

- 教师创建和管理课程（含章节化闯关题库）
- 教师创建教学班级、通过邀请码吸纳学生
- 学生自由完成课程闯关（游戏化学习）
- 教师按课程布置作业、学生提交、教师批改评分
- 个人主页收藏课程和作业（待实现）

### 非目标

- 直播/录播视频播放（课程章节仅支持文字描述，视频为未来扩展）
- 实时协作/在线白板
- 学分/成绩单正式认定
- 课程间复杂依赖关系（如先修课约束）

---

## 二、数据模型

### 2.1 ER 图

```mermaid
erDiagram
    user ||--o{ course : "1:N 授课教师"
    course ||--|| class : "1:1 教学班级"
    class ||--o{ user_class : "1:N 班级成员"
    user ||--o{ user_class : "1:N 加入班级"
    course ||--o{ course_chapter : "1:N 章节"
    course_chapter ||--o{ course_level : "1:N 关卡"
    course_level ||--o{ level_question : "1:N 闯关习题"
    course_level ||--o{ course_level : "1:1 前置关卡依赖"
    user ||--o{ user_level_progress : "1:N 闯关进度"
    course_level ||--o{ user_level_progress : "1:N 关卡进度"
    user ||--|| user_asset : "1:1 资产"
    user ||--o{ homework : "1:N 布置作业"
    class ||--o{ homework : "0..N:0..N 班级作业"
    homework ||--o{ homework_submission : "1:N 提交"
    user ||--o{ homework_submission : "1:N 学生提交"

    user {
        int id PK
        varchar username
        varchar real_name
        varchar email
        varchar avatar_url
    }

    course {
        int id PK
        varchar name "课程名称"
        int teacher_id FK "教师ID"
        int class_id FK "关联班级ID(待删除)"
        text description "课程介绍"
        int credits "学分"
        int hours "学时"
        varchar tags "标签JSON"
        varchar cover_image "封面图"
        tinyint status "1上架 0下架"
        int student_count "学习人数"
        decimal rating "评分"
    }

    class {
        int id PK
        int course_id FK "关联课程"
        int teacher_id FK "班主任"
        varchar class_name "班级名称"
        varchar invite_code UK "6位邀请码"
    }

    user_class {
        int id PK
        int user_id FK
        int class_id FK
        datetime join_time
    }

    course_chapter {
        int id PK
        int course_id FK
        varchar chapter_name "章节名"
        int sort_order "排序"
    }

    course_level {
        int id PK
        int chapter_id FK
        varchar level_name "关卡名"
        int sort_order "排序"
        int prerequisite_level_id "前置关卡(自引用)"
        int required_stars "解锁所需星数"
        int coin_reward "金币奖励"
    }

    level_question {
        int id PK
        int level_id FK
        varchar question_type "SINGLE_CHOICE/FILL_BLANK"
        text stem "题干"
        varchar option_a,b,c,d "选项"
        varchar correct_answer "正确答案"
        text explanation "解析"
        int sort_order
    }

    user_level_progress {
        int id PK
        int user_id FK
        int level_id FK
        int stars "获得星数"
        tinyint is_completed "是否通关"
        int attempt_count "尝试次数"
        datetime completion_time
    }

    user_asset {
        int id PK
        int user_id FK UK
        int total_coins "总金币"
        int continuous_days "连续学习天数"
        int max_continuous_days "最长连续天数"
        int total_levels_passed "总通关数"
        int total_stars "总星数"
        date last_checkin_date "最后签到日期"
    }

    homework {
        int id PK
        varchar title
        text content
        int class_id FK "关联班级(可为空)"
        int teacher_id FK "布置教师"
        datetime deadline "截止时间"
    }

    homework_submission {
        bigint id PK
        int homework_id FK
        int student_id FK
        text content "提交内容"
        int score "分数"
        text comment "教师评语"
        datetime submit_time
        datetime grade_time
    }
```

### 2.2 核心关系约束

| 关系 | 基数 | 说明 |
|------|------|------|
| 教师 → 课程 | 1:N | 每门课有一个授课教师，所有教师共享管理权限（见决策 #5） |
| 课程 → 班级 | 1:1 | 一个课程仅一个教学班级，`class.course_id` 加 UNIQUE 约束 |
| 学生 → 课程 | N:N | 通过班级间接关联，一个学生可加入多个班级从而接入多门课程 |
| 课程 → 章节 | 1:N | 一章多节，sort_order 排序 |
| 章节 → 关卡 | 1:N | 一章多关，关卡间可配置前置依赖（同章节内） |
| 关卡 → 习题 | 1:N | 一关多题，支持单选和填空 |
| 课程 → 作业 | 1:N | 一门课可布置多次作业，作业关联班级（可为空） |

### 2.3 关卡解锁逻辑

```
关卡是否解锁 = (无前置关卡) OR (前置关卡已通关 AND 获得星数 >= 所需星数)
```

- 前置关卡引用 `prerequisite_level_id` 限制在同章节内
- `required_stars` 默认为 1
- 创建关卡时自动将同章节最后一个关卡设为前置

---

## 三、架构设计

### 3.1 模块依赖

```
                    ┌──────────────┐
                    │   auth/user  │  ← 认证与用户基础
                    └──────┬───────┘
                           │
          ┌────────────────┼────────────────┐
          │                │                 │
   ┌──────▼──────┐  ┌─────▼──────┐  ┌──────▼──────┐
   │   course    │  │  classes   │  │  homework   │
   │ (课程CRUD)  │  │ (班级管理) │  │ (作业批改)  │
   └──────┬──────┘  └─────┬──────┘  └──────┬──────┘
          │               │                 │
          │        ┌──────▼──────┐          │
          └───────►│  challenge  │◄─────────┘
                   │ (闯关系统)  │
                   └─────────────┘
```

- **course** 不依赖其他业务模块（仅依赖 user）
- **classes** 依赖 course（班级必须绑定课程）
- **challenge** 依赖 course（章节属于课程）
- **homework** 依赖 user，通过 classId 可选关联班级

### 3.2 分层架构（以 challenge 为例）

```
┌──────────────────────────────────────┐
│  Controller 层                       │
│  AdminChallengeController            │  ← 路由前缀: /api/admin
│  StudentChallengeController          │  ← 路由前缀: /api
├──────────────────────────────────────┤
│  Service 层                          │
│  ChallengeService (核心编排)         │  ← 关卡地图构建、解锁判断、答题结算
│  ChapterService / LevelService       │  ← 单表 CRUD
│  QuestionService / UserAssetService  │
├──────────────────────────────────────┤
│  Mapper 层 (MyBatis-Plus BaseMapper) │  ← 直接与 DB 交互
├──────────────────────────────────────┤
│  Entity 层                           │  ← 与表一一对应
└──────────────────────────────────────┘
```

---

## 四、API 设计

### 4.1 课程 (course)

| 方法 | 路径 | 角色 | 说明 |
|------|------|------|------|
| GET | `/api/courses` | 学生 | 上架课程列表，支持关键词搜索 |
| GET | `/api/courses/{id}` | 学生 | 课程详情 |
| GET | `/api/courses/{id}/chapters` | 学生 | 获取课程章节 |
| GET | `/api/courses/{id}/has-challenges` | 学生 | 检查是否有闯关内容 |
| GET | `/api/courses/with-challenges` | 学生 | 筛选有闯关的课程 |
| GET | `/api/admin/courses` | 教师 | 课程列表（按名称/教师/状态筛选） |
| GET | `/api/admin/courses/{id}` | 教师 | 课程详情 |
| POST | `/api/admin/courses` | 教师 | 创建课程 |
| PUT | `/api/admin/courses/{id}` | 教师 | 更新课程 |
| DELETE | `/api/admin/courses/{id}` | 教师 | 删除课程 |
| PATCH | `/api/admin/courses/{id}/toggle` | 教师 | 上下架切换 |
| POST | `/api/admin/courses/upload` | 教师 | 封面上传 |

### 4.2 班级 (classes)

| 方法 | 路径 | 角色 | 说明 |
|------|------|------|------|
| GET | `/api/admin/classes` | 教师 | 所有班级列表 |
| GET | `/api/admin/classes/{id}` | 教师 | 班级详情 |
| POST | `/api/admin/classes` | 教师 | 创建班级（自动生成邀请码） |
| PUT | `/api/admin/classes/{id}` | 教师 | 更新班级信息 |
| DELETE | `/api/admin/classes/{id}` | 教师 | 解散班级（级联删除成员） |
| GET | `/api/admin/classes/{id}/members` | 教师 | 班级成员列表 |
| POST | `/api/admin/classes/{id}/members` | 教师 | 添加学生 |
| DELETE | `/api/admin/classes/{id}/members/{userId}` | 教师 | 移除学生 |
| POST | `/api/classes/join` | 学生 | 通过邀请码加入班级 |
| GET | `/api/classes/my` | 学生 | 我的班级列表 |

### 4.3 闯关 (challenge)

| 方法 | 路径 | 角色 | 说明 |
|------|------|------|------|
| GET | `/api/admin/chapters` | 教师 | 按课程查章节 |
| POST | `/api/admin/chapters` | 教师 | 创建章节 |
| PUT | `/api/admin/chapters/{id}` | 教师 | 更新章节 |
| DELETE | `/api/admin/chapters/{id}` | 教师 | 删除章节 |
| GET | `/api/admin/levels` | 教师 | 按章节查关卡 |
| POST | `/api/admin/levels` | 教师 | 创建关卡 |
| PUT | `/api/admin/levels/{id}` | 教师 | 更新关卡 |
| DELETE | `/api/admin/levels/{id}` | 教师 | 删除关卡 |
| GET | `/api/admin/questions` | 教师 | 按关卡查习题 |
| POST | `/api/admin/questions` | 教师 | 创建习题 |
| PUT | `/api/admin/questions/{id}` | 教师 | 更新习题 |
| DELETE | `/api/admin/questions/{id}` | 教师 | 删除习题 |
| GET | `/api/challenges/map` | 学生 | 闯关地图（按课程+章节+关卡状态） |
| GET | `/api/challenges/levels/{levelId}/questions` | 学生 | 进入关卡获取习题（不含答案） |
| POST | `/api/challenges/questions/submit` | 学生 | 提交单题答案 |
| POST | `/api/challenges/levels/{levelId}/complete` | 学生 | 通关结算（星星+金币） |
| GET | `/api/challenges/levels/{levelId}/review` | 学生 | 已通关关卡回顾（含答案） |
| GET | `/api/challenges/assets` | 学生 | 资产详情 |

### 4.4 作业 (homework)

| 方法 | 路径 | 角色 | 说明 |
|------|------|------|------|
| GET | `/api/student/homeworks` | 学生 | 我的作业列表 |
| GET | `/api/student/homeworks/{id}` | 学生 | 作业详情 |
| POST | `/api/student/homeworks/{id}/submit` | 学生 | 提交作业（截止日期检查） |
| GET | `/api/student/homeworks/{id}/my-submission` | 学生 | 查看提交状态 |
| GET | `/api/admin/homeworks` | 教师 | 我的作业列表 |
| GET | `/api/admin/homeworks/{id}` | 教师 | 作业详情 |
| POST | `/api/admin/homeworks` | 教师 | 布置作业 |
| PUT | `/api/admin/homeworks/{id}` | 教师 | 更新作业 |
| DELETE | `/api/admin/homeworks/{id}` | 教师 | 删除作业 |
| GET | `/api/admin/homeworks/{id}/submissions` | 教师 | 提交列表 |
| PUT | `/api/admin/homeworks/submissions/{submissionId}/grade` | 教师 | 评分 |

---

## 五、核心业务流程

### 5.1 课程创建与上下架

```
教师创建课程 → 填写名称/介绍/学分/学时/标签/封面
             → status=0 (下架)
             → 编辑章节/关卡/习题
             → status=1 (上架)
             → 学生在课程中心可见
```

### 5.2 班级生命周期

```
教师创建班级 → 选课程 → 自动从课程继承teacher_id
            → 系统生成6位唯一数字邀请码
            → 学生输入邀请码加入
            → 教师可随时增删成员
            → 解散班级 → 级联删除user_class关联
```

**邀请码生成**: `ClassService.java` 中用 `Random.nextInt(100000, 999999)` 生成6位码，循环检查数据库唯一性。

### 5.3 闯关完整流程

```
学生进入闯关 → GET /challenges/map → 展示章节-关卡树
             ├─ 锁定关卡: 灰色,不可点击
             ├─ 解锁关卡: 亮色,可进入
             └─ 已通关关卡: 显示星级,可回顾

进入关卡 → GET /levels/{id}/questions → 获取习题(不含答案)
         → 逐题作答 → POST /questions/submit → 每题即时反馈对错
         → 全部完成 → POST /levels/{id}/complete?errorCount=N
         → 结算:
            ├─ stars = 3 (0错) / 2 (1-2错) / 1 (3+错)
            ├─ coins += coin_reward × stars/3
            ├─ total_coins 累加
            └─ 解锁下一关 (满足条件时)

通关后 → GET /levels/{id}/review → 回顾题目+正确答案+解析
```

### 5.4 作业生命周期

```
教师布置作业 → POST /api/admin/homeworks {title, content, classId?, deadline}
学生查看作业 → GET /api/student/homeworks (我的班级作业列表)
学生提交作业 → POST /api/student/homeworks/{id}/submit (截止日期校验)
教师查看提交 → GET /api/admin/homeworks/{id}/submissions
教师评分   → PUT /api/admin/homeworks/submissions/{id}/grade {score, comment}
学生查看评分 → GET /api/student/homeworks/{id}/my-submission
```

---

## 六、设计决策

| 日期 | 决策 | 理由 | 影响 |
|------|------|------|------|
| 2026-07-07 | 课程与班级为 1:1 关系 | 简化设计，避免空班级和不必要的复杂度。一门课仅有一个教学班，课程管内容、班级管学生加入 | `class.course_id` 加 UNIQUE 约束，`course.class_id` 冗余字段标记删除 |
| 2026-07 | 闯关用自引用前置依赖 | `prerequisite_level_id` 形成单向链表，无需额外依赖表 | 关卡只能线性解锁，不支持 DAG 分支 |
| 2026-07 | 邀请码为6位纯数字 | 比字母数字混合更易口头传达和输入，教师可人工控制成员增减 | 无过期/次数限制，安全性依赖教师主动管理 |
| 2026-07 | 闯关和作业独立完成 | 闯关为学生自主学习，作业为教师驱动，两者无耦合 | 闯关进度不影响作业，反之亦然 |
| 2026-07 | 所有教师共享课程管理权限 | 系统当前角色模型为教师(含管理员)+学生，无细粒度数据权限，适合小团队场景 | 教师 A 可编辑教师 B 的课程，未来可能需要隔离 |
| 2026-07 | 教师自助注册 | 无需管理员审批，降低使用门槛 | 任何注册教师均可创建课程和班级 |
| 2026-07 | 关卡解锁限制在同章节内 | 避免跨章节的复杂依赖图，降低学生认知负担 | 章节间完全独立，无法实现章节间的前置解锁 |

---

## 七、已知问题与技术债务

### 7.1 亟待修复

| 问题 | 位置 | 严重度 | 说明 |
|------|------|--------|------|
| 学生作业列表未按班级过滤 | `HomeworkController.java:126-130` `getUserClassIds()` | **高** | 硬编码返回 `[-1]`，实际查询所有作业而非仅本班作业。将单独开 issue 处理 |
| `course.class_id` 字段待删除 | `course` 表 + Entity | **中** | 课程与班级关系已定为 1:1，此反向引用冗余。确认删除 |

### 7.2 技术债务

| 债务 | 原因 | 计划 |
|------|------|------|
| `homework.class_id` 可为空 | 原计划在班级模块就绪前先上线作业功能 | 待班级模块稳定后改为 NOT NULL |
| 关卡依赖为单向链表 | 初期设计简化，不支持分支并行 | 如需树形/DAG 依赖，需重构解锁逻辑 |
| 章节无内容类型区分 | 当前仅有 `chapter_name` 和 `sort_order` | 需扩展字段区分视频/文字章节，并添加内容存储 |
| 邀码无过期机制 | 未考虑时效性需求 | 如需安全加固可加 `expire_time` 和 `max_uses` |
| 闯关答案明文传输 | 前端提交答案时服务端校验后返回对错 | 可接受，因为所有题目答案在服务端校验 |
| 缺少 `created_by` 等审计字段 | `course`/`homework` 表无操作审计 | 非核心需求，暂不处理 |

### 7.3 安全注意事项

| 关注点 | 现状 | 风险 |
|--------|------|------|
| 教师权限 | 所有教师可管理所有课程 | 低—系统定位为校内教师共享平台 |
| 学生加入班级 | 仅需6位邀请码，无验证 | 低—邀请码凭猜测碰撞概率低（需猜中教师+课程+班级） |
| 习题答案 | 学生端 API 不返回答案，仅 review 接口在通关后可用 | 安全—服务端校验 `is_completed=1` 才返回答案 |
| 作业提交 | 截止日期校验在服务端 | 安全—`submit()` 方法判断 `now > deadline` |
| 输入验证 | DTO 使用 Bean Validation（`@NotBlank`, `@NotNull`） | 基础覆盖—XSS 未专门过滤，内容为富文本低风险 |
| 文件上传 | 封面图上传至 `/uploads/` | 需确认文件类型白名单和大小限制已配置 |

---

## 八、待实现功能

### 8.1 个人主页收藏

需要新建 `user_bookmark` 表：

```sql
CREATE TABLE user_bookmark (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    target_type VARCHAR(20) NOT NULL COMMENT 'course/homework',
    target_id INT NOT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_target (user_id, target_type, target_id)
);
```

API 规划:
- `POST /api/bookmarks` — 收藏
- `DELETE /api/bookmarks?type=course&id=123` — 取消收藏
- `GET /api/bookmarks?type=course` — 收藏列表

### 8.2 Issue #1: 修复学生作业列表未按班级过滤

> **Labels**: `bug` `priority-high` `module:homework` `module:classes`

#### Background

`HomeworkController.java` 中 `getUserClassIds()` 方法硬编码返回 `[-1]`，导致学生端 `GET /api/student/homeworks` 返回全库作业而非仅本班作业。此方法为班级模块未就绪时的占位实现。

#### Problem

学生 A（加入班级 X）能看到教师布置给班级 Y 的作业，造成数据泄露。学生端作业列表杂乱无章，无法区分哪些是"我该做的"。

#### Proposed Solution

```java
// HomeworkController.java — getUserClassIds()
private List<Integer> getUserClassIds() {
    Long userId = CurrentUserInfoHolder.getCurrentUserId();
    return userClassMapper.selectList(
        new LambdaQueryWrapper<UserClass>()
            .eq(UserClass::getUserId, userId)
    ).stream()
     .map(UserClass::getClassId)
     .collect(Collectors.toList());
}
```

同时在 `HomeworkService.getHomeworksByClassIds()` 中加 `class_id IN (...)` 过滤。

#### Acceptance Criteria

- [ ] 学生 A（仅加入班级 X）访问 `GET /api/student/homeworks`，只返回班级 X 关联的作业
- [ ] 学生未加入任何班级时返回空列表（而非全库作业）
- [ ] 教师端不受影响（`/api/admin/homeworks` 仍按 `teacher_id` 查询）
- [ ] `HomeworkController` 注入 `UserClassMapper` 依赖

#### Related Files

| 文件 | 说明 |
|------|------|
| `backend/.../module/homework/controller/HomeworkController.java:126-130` | 待修复方法 |
| `backend/.../module/classes/mapper/UserClassMapper.java` | 查询学生班级关联 |
| `backend/.../module/classes/entity/UserClass.java` | 关联实体 |

---

### 8.3 Issue #2: 学生成绩页后端 API

> **Labels**: `feature` `priority-medium` `module:homework` `module:challenge` `scope:student`

#### Background

前端 `student/views/grades/GradesView.vue` 及路由已就绪，页面包含课程成绩卡片和闯关统计区域，但后端无对应数据接口，页面目前为空壳。

#### Problem

学生无法查看自己的学习成绩——看不到每门课作业得分、教师评语，也看不到闯关总星数/通关数等进度统计。

#### Proposed Solution

新增两个学生端 API：

**1. 成绩汇总**

```
GET /api/student/grades
```

按课程分组返回该学生的所有作业提交记录及评分：

```json
{
  "code": 200,
  "data": [
    {
      "courseId": 1,
      "courseName": "数据结构",
      "homeworks": [
        {
          "homeworkId": 10,
          "title": "第一次作业：线性表",
          "deadline": "2026-07-15T23:59:59",
          "submitted": true,
          "score": 85,
          "comment": "思路清晰，注意边界条件",
          "submitTime": "2026-07-14T10:30:00",
          "gradeTime": "2026-07-16T09:00:00"
        }
      ],
      "averageScore": 85.0
    }
  ]
}
```

**2. 闯关统计**（可直接复用现有 `GET /api/challenges/assets`）

```json
{
  "totalStars": 42,
  "totalLevelsPassed": 18,
  "totalCoins": 520,
  "continuousDays": 7,
  "maxContinuousDays": 14
}
```

#### Acceptance Criteria

- [ ] `GET /api/student/grades` 按课程分组返回作业成绩，含教师评语
- [ ] 未加入班级的课程不展示
- [ ] 未布置作业的课程显示"暂无作业"
- [ ] 前端 `GradesView.vue` 对接 API 并渲染数据
- [ ] 闯关统计区域对接 `GET /api/challenges/assets`

#### Related Files

| 文件 | 说明 |
|------|------|
| `frontend/src/student/views/grades/GradesView.vue` | 成绩页面（需对接数据） |
| `frontend/src/router/index.js` | 路由 `/student/grades` 已配置 |
| `backend/.../module/homework/controller/HomeworkController.java` | 新增学生端成绩汇总端点 |
| `backend/.../module/homework/mapper/HomeworkSubmissionMapper.java` | 新增按学生+课程聚合查询 |

---

### 8.4 Issue #3: 章节内容类型扩展（视频/文字）

> **Labels**: `feature` `priority-low` `module:challenge` `scope:future`

#### Background

当前 `course_chapter` 表仅存储 `chapter_name` 和 `sort_order`，所有章节为纯文字描述占位。需求要求区分视频章节和文字章节。

#### Problem

教师无法上传或关联视频内容，章节缺少实际教学内容载体。"闯关"独立于章节内容存在，视频课 + 闯关练习的典型教学模式无法实现。

#### Proposed Solution

**Phase 1 — 数据库扩展**

```sql
ALTER TABLE course_chapter
    ADD COLUMN content_type VARCHAR(10) NOT NULL DEFAULT 'TEXT' COMMENT 'TEXT / VIDEO',
    ADD COLUMN content TEXT COMMENT '文字内容或视频简介',
    ADD COLUMN video_url VARCHAR(500) COMMENT '视频地址';
```

**Phase 2 — 管理端支持**

- 创建/编辑章节时允许选择内容类型（TEXT / VIDEO）
- TEXT 类型展示富文本编辑器
- VIDEO 类型展示视频 URL 输入框 + 预览
- `POST/PUT /api/admin/chapters` 的 DTO 增加 `contentType`、`content`、`videoUrl` 字段

**Phase 3 — 学生端展示**

- 课程详情页 `CourseDetailView.vue` 的章节列表中，视频章节显示播放图标
- 点击视频章节展开内嵌播放器（如 Video.js 或原生 `<video>`）

#### Acceptance Criteria

- [ ] `course_chapter` 表新增 `content_type`、`content`、`video_url` 三个字段
- [ ] 管理端章节表单支持切换 TEXT / VIDEO 类型并录入对应内容
- [ ] 学生端课程详情页区分展示文字章节和视频章节
- [ ] 视频章节支持在线播放（URL 来源不限，暂不自建视频托管）
- [ ] 已有章节默认 `content_type='TEXT'`，功能不受影响

#### Related Files

| 文件 | 说明 |
|------|------|
| `backend/.../module/challenge/entity/Chapter.java` | Entity 需新增字段 |
| `backend/.../module/challenge/controller/AdminChallengeController.java` | 管理端章节 CRUD |
| `backend/.../module/challenge/dto/ChapterCreateRequest.java` | DTO 扩展 |
| `frontend/src/admin/views/courses/CoursesView.vue` | 课程管理页内的章节管理 |
| `frontend/src/student/views/courses/CourseDetailView.vue` | 课程详情页的章节列表 |
| `sql/schema.sql` | 表结构变更 |

---

## 九、与其他模块的交互

```
                    ┌─────────────┐
                    │   个人主页   │
                    │ usercenter  │
                    └──────┬──────┘
                           │ 收藏课程/作业 (待实现)
          ┌────────────────┼────────────────┐
          │                │                 │
   ┌──────▼──────┐  ┌─────▼──────┐  ┌──────▼──────┐
   │   course    │  │  homework  │  │  challenge  │
   │   课程中心   │  │   作业系统  │  │   闯关系统   │
   └──────┬──────┘  └─────┬──────┘  └──────┬──────┘
          │               │                 │
          └───────────────┼─────────────────┘
                          │
                   ┌──────▼──────┐
                   │   classes   │
                   │   班级管理   │
                   └─────────────┘
```

- **课程中心** (`student/views/courses`) — 浏览、搜索课程，查看详情和目录，进入闯关
- **作业系统** — 依赖班级确定学生范围，独立于闯关
- **闯关系统** — 依赖课程和章节，独立于班级和作业
- **个人主页** (待实现) — 聚合展示收藏的课程和作业、学习统计

---

## 十、变更历史

| 日期 | 变更 | 理由 |
|------|------|------|
| 2026-07-07 | 初始设计文档 | 课程班级系统综合设计（course/classes/challenge/homework） |
| 2026-07-07 | Grill-me 面试确认 8 项决策 | 课程:班级 1:1、教师共享权限、删除 class_id 字段、getUserClassIds 独立 issue、章节内容后续迭代、邀请码保持简单、关卡线性依赖保持、成绩模块独立 issue |
