# 小组 Git 代码管理规范

## 一、适用场景

五人小组、两周短周期项目。前后端分离开发，目标交付一个可用版本。

---

## 二、分支模型

只有三类分支：

```
main （正式版本）
  ↑
develop （开发集成分支）
  ↑
feature/* （个人功能分支）
```

| 分支 | 用途 | 生命周期 |
|------|------|---------|
| main | 存放最终交付版本，只能从 develop 合并 | 长期 |
| develop | 日常工作集成分支 | 长期 |
| feature/* | 个人开发某个功能 | 临时，合并后删除 |

---

## 三、分支命名

```
feature/(backend|frontend|project)-(kebab-case描述)
```

- `backend` — 改后端
- `frontend` — 改前端
- `project` — 项目级（初始搭建、改 `.gitignore`、改 `docs/`、改 `sql/` 等不涉及具体前后端代码的改动）

正确示例：

```
feature/backend-login-db-establish
feature/frontend-form-fill-improve
feature/backend-ai-data-analysis
feature/project-init-scaffold
```

错误示例：

```
feature/login            ← 没标明范围
feature/backend_fix_bug  ← 蛇形命名，应用连字符
feature/fix-upload       ← 没标明范围
```

---

## 四、前后端严格分离

- **后端开发者只改 `backend/` 目录**
- **前端开发者只改 `frontend/` 目录**
- 共享文件（如 `.gitignore`、`README.md`、`docs/`、`sql/`）两端都可以改，但改之前先在群内说一声。此类改动用 `project` scope，分支用 `feature/project-xxx`

---

## 五、开发流程

### 5.1 开始一个新功能

```bash
# 1. 切到 develop 并拉最新
git checkout develop
git pull origin develop

# 2. 从 develop 创建自己的 feature 分支
git checkout -b feature/backend-你的功能描述
```

### 5.2 开发与提交

在 feature 分支上开发，**小步提交**，不要攒一大堆再提交。

### 5.3 推送到远程

```bash
git push origin feature/backend-你的功能描述
```

### 5.4 发起 Pull Request（PR）

PR 方向：**feature 分支 → develop**

- **必须至少一个人审核后才能合并**
- PR 合并后，**远程 feature 分支将被删除**

### 5.5 继续下一个功能

```bash
git checkout develop
git pull origin develop
git checkout -b feature/backend-下一个功能
```

---

## 六、项目收尾

全部功能完成后，由组长将 `develop` 合并到 `main`：

```bash
git checkout main
git pull origin main
git merge develop
git push origin main
```

---

## 七、Commit 提交格式

```
类型(scope): 简短描述

- 细节条目1
- 细节条目2
```

### 7.1 类型

| 类型 | 含义 | 示例 |
|------|------|------|
| feat | 新增功能 | feat(backend): 新增用户登录接口 |
| fix | 修复 Bug | fix(frontend): 修复表单提交后页面不刷新 |
| refactor | 代码重构 | refactor(backend): 重构数据库查询逻辑 |
| doc | 文档修改 | doc(backend): 更新接口文档 |
| chore | 配置/依赖/构建 | chore(backend): 修改数据库连接配置 |
| test | 测试相关 | test(backend): 新增用户模块单元测试 |

### 7.2 scope

**只能是 `backend`、`frontend` 或 `project`**。

- `backend` — 后端代码
- `frontend` — 前端代码
- `project` — 项目级改动（初始搭建、文档、配置、SQL 等不涉及具体前后端代码的改动）

### 7.3 完整示例

```text
feat(backend): 新增登录与权限校验功能

- 新增用户登录接口 POST /api/auth/login
- 新增 JWT Token 生成与校验逻辑
- 新增角色权限中间件
```

```text
fix(frontend): 修复表单设计器字段拖拽后丢失关联规则

- 修复拖拽排序后 display_logic 未同步的问题
- 修复子表单字段校验规则丢失问题
```

```text
chore(project): 初始化前后端项目脚手架

- 创建 backend/ Spring Boot 项目结构
- 创建 frontend/ Vue + Vite 项目结构
- 添加 .gitignore 忽略规则
```

### 7.4 禁止的写法

```text
修改
改了一点
update
111
修复bug
提交代码
将ai响应超时改为2分钟          ← 没写类型和 scope
```

---

## 八、禁止行为

1. **禁止提交任何包含密码、API Key、数据库连接信息、密钥的文件**。这类信息一律通过 `.env` / 配置文件管理，且配置文件必须加入 `.gitignore`。
2. **禁止强制推送（`git push --force`）**，覆盖他人代码。
3. 禁止直接向 `develop` 或 `main` 推送代码，必须通过 PR 合并。
4. 禁止提交无法运行的代码到 `develop`。

---

## 九、`.gitignore` 注意事项

以下类型的文件/目录**必须忽略**，不能提交到仓库：

| 类别 | 具体内容 | 说明 |
|------|---------|------|
| 依赖 | `node_modules/` | 前端 npm 依赖 |
| 构建产物 | `frontend/dist/`、`backend/target/`、`*.class`、`out/` | 编译/打包输出 |
| IDE 配置 | `.idea/`、`.vscode/`、`*.iml` | JetBrains / VS Code 私有配置 |
| OS 文件 | `.DS_Store`、`Thumbs.db` | macOS / Windows 系统文件 |
| 秘钥配置 | `.env`、`.env.*`、`application-local.yml` | 含密钥/本地配置，绝对不准提交 |
| 上传文件 | `uploads/`、`backend/uploads/` | 用户上传的文件 |
| 日志 | `*.log`、`backend/logs/` | 本地日志 |

**提交流程检查清单**：提交前看一眼 `git status`，如果出现以上类型的文件，先加到 `.gitignore` 再提交。

---

## 十、遇到冲突怎么办

冲突很少见（前后端分离），如果遇到，自己拉最新 develop 在本地解决后再 push。

---

## 十一、快速自查清单

每次提交前自问：

- [ ] 类型和 scope 写对了吗？
- [ ] 我是不是只改了自己负责的端（backend/frontend），或跨端改动用了 project？
- [ ] 有没有不小心把密钥、本地配置、IDE 文件提交上去？
- [ ] 分支是从 develop 拉出来的吗？
- [ ] 代码能跑吗？
