# 高校实验室预约管理系统

基于 **Spring Boot 4.1.1 + Java 21 + MySQL 8 + Vue 3 + Vite + Element Plus + Axios + ECharts** 的前后端分离实验室预约系统。系统围绕高校实验室预约业务，提供学生、教师、管理员三类角色的完整业务流程：学生查看实验室与时段并提交预约，教师审核预约，管理员维护资源、公告、规则，上传实验室封面并查看 ECharts 数据看板；Vue 页面提供可开关的 AI 智能问答与实验室推荐助手，并支持管理员开关的规则自动审批。

前端 Vue SPA 是默认入口，部署在 `/app/`；后端提供标准 RESTful JSON 接口，使用 JWT Bearer Token 与 `@PreAuthorize` 权限点进行鉴权。数据库由 Flyway 在应用启动时自动迁移，也可以通过 `sql/lab_reservation.sql` 手动初始化。

> 历史说明：`backend/src/main/resources/templates` 中的 Thymeleaf 页面是课程前期版本，保留作迁移参考；默认入口、README 与答辩演示均使用 Vue SPA。

## 一、技术栈

| 层次 | 技术选型 |
| --- | --- |
| 后端 | Spring Boot 4.1.1、Spring MVC、Java 21、Maven Wrapper |
| 持久层 | Spring Data JPA、Hibernate 7、Specification、JPQL/原生 SQL |
| 数据库 | MySQL 8.0（utf8mb4）、HikariCP、Flyway 迁移 |
| 前端 | Vue 3、Vite 6、Vue Router、Pinia、Element Plus、Axios、ECharts 6 |
| AI 助手 | 可选 OpenAI 兼容接口（DeepSeek / 通义千问），未配置时规则兜底 |
| 安全 | Spring Security 7、无状态 JWT、BCrypt、`@PreAuthorize` 权限点 |
| 测试 | JUnit 5、MockMvc、H2 测试库、JaCoCo |
| 部署 | Docker 三阶段构建、Docker Compose、MySQL 健康检查与数据卷 |

## 二、工程结构

```text
实验室预约管理系统/
├── backend/                         # Spring Boot 后端（Maven 工程）
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd / .mvn/
│   └── src/
│       ├── main/java/com/campus/lab/
│       │   ├── controller/          # 页面控制器（历史版本）与 api/ REST 接口
│       │   ├── service/             # 业务逻辑
│       │   ├── repository/          # 数据访问
│       │   ├── entity/              # JPA 实体
│       │   ├── form/                # 请求表单与校验
│       │   ├── vo/                  # API 响应对象
│       │   ├── config/              # Security、Web、数据权限初始化
│       │   ├── security/            # JWT、认证入口、拒绝处理
│       │   └── common/              # 角色、状态、异常、分页工具
│       └── main/resources/
│           ├── application.yml
│           ├── db/migration/        # Flyway V1 ~ V3
│           └── templates/           # 历史 Thymeleaf 页面
├── frontend/                        # Vue 3 SPA
│   └── src/
│       ├── api/                     # 按业务拆分的接口封装
│       ├── components/              # 通用页头、状态标签、预约详情抽屉、ECharts、AI 助手
│       ├── layouts/                 # 角色菜单布局
│       ├── router/                  # 路由与角色守卫
│       ├── stores/                  # Pinia 登录状态
│       └── views/                   # 实验室、预约、审核、管理页面
├── sql/
│   └── lab_reservation.sql          # 完整初始化脚本（含演示数据）
├── docs/                            # 需求、架构、接口、权限、测试报告
├── ai/                              # 实验室时段推荐实验脚本与模型分析
├── Dockerfile                       # 三阶段构建：前端 → JAR → JRE
├── docker-compose.yml               # MySQL 8 + market 应用
├── .env.example
├── .dockerignore
└── README.md
```

## 三、环境要求

- JDK 21（`java -version` 显示 21）
- Node.js 20+（前端构建使用 pnpm 9）
- MySQL 8.0（本地默认端口 3306）
- Docker Desktop（可选，用于 Compose 一键部署）

## 四、快速启动

### 1. 准备数据库

本地已有 MySQL 时，先创建一个空库或数据库：

```sql
CREATE DATABASE lab_reservation DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
```

启动后端时 Flyway 会自动执行 `backend/src/main/resources/db/migration` 下的 V1～V4 迁移。

也可以手动导入完整脚本（脚本会重建 `lab_reservation` 库，请勿在正式库执行）：

```bash
mysql -u root -p < sql/lab_reservation.sql
```

> 手工导入完整库后，Flyway 会把现有库基线为 V1，并继续执行 V2、V3、V4；V2 使用 `CREATE TABLE IF NOT EXISTS`，V3 为 `lab_info` 增加封面图字段，V4 增加自动审批开关，不会破坏已有数据。

### 2. 配置环境变量

复制根目录 `.env.example` 为 `.env`，填写数据库、JWT、上传目录等参数：

```bash
# macOS / Linux
cp .env.example .env
# Windows
copy .env.example .env
```

至少需要配置：

- `DB_HOST`、`DB_PORT`、`DB_NAME`、`DB_USERNAME`、`DB_PASSWORD`
- `JWT_SECRET`（至少 32 字节）
- `SERVER_PORT`（默认 8080）
- `JWT_EXPIRE_MINUTES`（默认 120）
- `UPLOAD_DIR`

从 `backend/` 启动时，`application.yml` 会依次尝试加载 `backend/.env` 和项目根目录 `../.env`。`.env` 已被 `.gitignore` 忽略。

AI 助手为**可选配置**，在 `.env` 或服务器环境变量中追加即可（不填时使用规则回答/规则推荐）：

```bash
AI_ENABLED=false
AI_BASE_URL=https://api.deepseek.com
AI_MODEL=deepseek-chat
AI_API_KEY=
# 可选：通义千问兼容模式
# AI_BASE_URL=https://dashscope.aliyuncs.com/compatible-mode/v1
# AI_MODEL=qwen-plus
```

> 将 `AI_ENABLED=true` 并填写 `AI_API_KEY` 后，重启后端才会真正调用大模型；密钥只放在服务器环境变量，不进入前端和 Git。

### 3. 启动后端

```bash
cd backend

# Windows
.\\mvnw.cmd spring-boot:run
# macOS / Linux
./mvnw spring-boot:run
```

访问 <http://localhost:8080/> 会跳转到 Vue SPA 的默认入口 <http://localhost:8080/app/>。

### 4. 构建并托管前端

```bash
cd frontend
pnpm install --frozen-lockfile
pnpm build

rm -rf ../backend/src/main/resources/static/app
mkdir -p ../backend/src/main/resources/static/app
cp -R dist/. ../backend/src/main/resources/static/app/
```

开发阶段也可以直接运行 `pnpm dev`，访问 <http://localhost:5173/app/>；Vite 会把 `/api` 代理到 `http://localhost:8080`。

### 5. Docker Compose 启动

需要 Docker Desktop 已启动，并先在根目录准备 `.env`（至少设置 `DB_PASSWORD`、`JWT_SECRET`）：

```bash
docker compose up -d --build
docker compose logs -f market
```

- `mysql:8.0` 启用 utf8mb4、健康检查和 `market_mysql_data` 数据卷。
- `market` 等待 MySQL 健康后启动，暴露 8080 端口，上传目录使用 `market_uploads` 数据卷。
- Flyway 自动执行 MySQL 迁移；默认访问 <http://localhost:8080/app/>。
- `docker compose down` 保留数据卷；`docker compose down -v` 会删除数据卷，请谨慎执行。

## 五、演示账号

Vue 登录接口按“学号 / 工号 / 管理员编号”登录，入参字段名为 `studentNo`。演示数据中的账号如下：

| 角色 | 用户名 | Vue 登录编号 | 密码 | 说明 |
| --- | --- | --- | --- | --- |
| 管理员 | admin | A0001 | 123456 | 全部管理权限 |
| 教师 | t001 | T001 | 123456 | 预约审核、查看全部预约 |
| 教师 | t002 | T002 | 123456 | 预约审核、查看全部预约 |
| 学生 | s001 | 2023001 | 123456 | 提交预约、查看/取消本人预约 |
| 学生 | s002 | 2023002 | 123456 | 提交预约、查看/取消本人预约 |
| 学生（禁用） | s004 | 2023004 | 123456 | 验证禁用账号无法登录 |

> 新注册用户和登录时自动升级的存量密码均使用 BCrypt 存储；演示数据中部分尚未登录过的存量密码仍为 MD5，仅用于教学演示。

## 六、Vue 功能页面

### 学生端

- 登录、学生注册
- 实验室列表：按名称/编号/位置搜索，按状态筛选，分页，显示管理员上传的实验室封面
- 实验室详情：查看开放时间、容量、封面图、设备台账、按日期查看时段
- 提交预约：选择实验室、日期、时段，填写实验名称、用途、人数、备注
- 我的预约：按状态、实验室、关键词、日期筛选；查看详情与审核时间线；取消未开始的预约

### 教师端

- 待审核 / 我审核过的记录
- 通过或驳回预约（驳回理由必填）
- 查看全部预约并筛选
- 查看预约详情与审核记录

### 管理员端

- 数据看板：用户、实验室、设备、预约总量；ECharts 折线图、环形图、条形图展示近 7 天趋势、状态分布和实验室排行
- 预约管理：多条件查询、单条强制取消、勾选批量强制取消
- 实验室管理：新增、编辑、删除；上传 JPG/PNG 封面图（最大 2MB），即时预览并显示在学生端
- 设备台账：新增、编辑、删除
- 教室管理：新增、编辑、删除
- 公告管理：发布、编辑、删除
- 规则配置：最长预约时长、最多提前天数、规则说明
- 用户管理：新增、编辑、启用/禁用、删除
- 自动审批：规则配置中可开启；通过全部业务校验的学生预约直接通过并记录“系统自动审批”，默认关闭
- AI 智能问答：规则、开放时间、设备、公告、我的预约；未配置密钥时自动切换规则回答
- AI 帮我选实验室（学生）：按日期、人数、时段和设备偏好筛选，返回候选实验室与可预约时段

## 七、核心业务规则

- 预约提交后为 `PENDING`（待审核）；教师审核后变为 `APPROVED` 或 `REJECTED`。
- 驳回必须填写理由；审核记录写入 `audit_record`。
- 同一实验室、同一日期、时间重叠且处于待审核/已通过状态的预约不可重复。
- 预约日期须在允许范围内；时段须在实验室开放时间内；人数不得超过容量；时长不得超过配置上限。
- 学生只能取消本人未开始的预约；管理员可以强制取消，支持批量取消。
- 定时任务将结束时间已过的待审核/已通过预约自动置为 `EXPIRED`。
- API 未登录返回 401/1002，权限不足返回 403/1003；预约详情、取消等归属校验在 Service 层完成。

## 八、API 概览

- 认证：`/api/auth/register`、`/api/auth/login`、`/api/auth/me`（同时支持 `/api/v1/auth`）
- 实验室：`/api/v1/labs`、`/{id}`、`/{id}/schedule`、`/{id}/equipments`
- 预约：`/api/v1/reservations`、`/options`、`/my`、`/{id}`、`/{id}/audits`、`/{id}/cancel`
- 教师：`/api/v1/teacher/audits`、`/audits/{id}`、`/teacher/reservations`
- 管理员预约：`/api/v1/admin/reservations`、`/{id}/force-cancel`、`/batch-cancel`
- 实验室维护：`/api/v1/admin/labs`、`/{id}`
- 文件上传：`/api/v1/admin/uploads/lab-image`；上传图片通过 `/uploads/**` 访问
- 设备：`/api/v1/equipments`、`/categories`、`/api/v1/admin/equipments`
- 教室：`/api/v1/classrooms`、`/filters`、`/api/v1/admin/classrooms`
- 用户：`/api/v1/admin/users`
- 公告：`/api/v1/announcements`、`/latest`、`/api/v1/admin/announcements`
- 规则：`/api/v1/config`、`/api/v1/admin/config`
- 看板：`/api/v1/admin/stats`
- AI 助手：`/api/v1/ai/status`、`/api/v1/ai/chat`、`/api/v1/ai/recommend`
- 健康检查：`/api/health`

完整接口字段与权限矩阵见 `docs/03-接口清单.md`。

## 九、测试与质量

```bash
cd backend
./mvnw test
```

- 当前自动化测试 73 个，覆盖认证、权限、预约、审核、审计、安全、请求 ID、用户/公告/规则/看板接口、文件上传服务、AI 问答/推荐兜底及 OpenAI 兼容客户端和自动审批规则。
- 测试使用 `test` Profile 和 H2 内存库，不连接开发库。
- JaCoCo 报告位于 `backend/target/site/jacoco/index.html`；测试说明见 `docs/06-测试报告.md`。

前端构建：

```bash
cd frontend
pnpm build
```

## 十、部署与文档

- [Dockerfile](Dockerfile)：`node:20-slim` 构建前端 → `maven:3.9-eclipse-temurin-21` 打包 JAR → `eclipse-temurin:21-jre` 运行。
- [docker-compose.yml](docker-compose.yml)：MySQL 8.0 + `market` 应用，含健康检查、数据卷与上传目录卷。
- [docs/01-需求.md](docs/01-需求.md)、[docs/02-架构.md](docs/02-架构.md)、[docs/03-接口清单.md](docs/03-接口清单.md)、[docs/06-测试报告.md](docs/06-测试报告.md)。
- [docs/07-实验报告草稿.md](docs/07-实验报告草稿.md)：实验报告正文草稿与截图索引（需套学院模板后打印）。
- [docs/08-答辩演示稿.md](docs/08-答辩演示稿.md)：现场演示流程与常见问答。
- [docs/09-AI助手接入说明.md](docs/09-AI助手接入说明.md)：大模型配置、接口、数据边界和验证方法。
- [docs/screenshots/](docs/screenshots/)：登录、学生预约、教师审核、管理员 ECharts 看板、实验室封面上传与预览、AI 助手问答/推荐、自动审批开关等运行截图。
- [prompt-log.md](prompt-log.md)：AI 辅助开发过程与排错记录。
- [ai/](ai/)：实验室时段占用预测实验脚本与分析图，作为 AI 辅助工程实践材料。

## 十一、云服务器部署

当前已部署到阿里云轻量应用服务器（Ubuntu 24.04）：

- 线上演示地址：<http://60.205.186.182/app/>
- 运行环境：Java 21、MySQL 8.0.46、Nginx 1.24、systemd。
- 部署方式：本地构建的可执行 JAR 上传到 `/opt/lab-reservation/app.jar`；systemd 服务 `lab-reservation` 负责启动和开机自启。
- 数据库：本机 MySQL 的 `lab_reservation` 库，由 Flyway 自动执行 V1～V4 迁移；应用账号仅允许 `127.0.0.1` 连接。
- 反向代理：Nginx 监听 80，转发到 `127.0.0.1:8080`；公网只开放 80、22，不直接暴露 MySQL 和 8080。
- 上传目录：`/opt/lab-reservation/uploads`（服务器上已上传实验室封面）；环境变量配置在服务器 `/etc/lab-reservation.env`（不提交到仓库）。
- AI 助手：服务器已加入 `AI_ENABLED`、`AI_BASE_URL`、`AI_MODEL` 等配置位；当前未填写密钥时页面显示“规则模式”，填写 `AI_API_KEY` 并重启后自动切换“大模型模式”。
- 域名：购买完成后，在阿里云云解析添加 A 记录指向 `60.205.186.182` 即可；当前 Nginx 使用默认站点，可继续配置 HTTPS。
