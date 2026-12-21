# AI 辅助开发过程记录（prompt-log）

> 本项目采用 Vibe Coding 方式开发：AI 参与需求拆解、代码草稿、排错与文档整理；关键业务规则、数据库设计、权限边界和最终结果由开发者核对，并通过自动化测试和浏览器操作验证。

## 1. 工程与安全阶段

| 日期 | 任务 | AI 参与内容 | 验证方式 |
| --- | --- | --- | --- |
| 2026-12-20 | Spring Boot 4.1.1 + Java 21 工程整理 | 协助检查 Maven 依赖、安全配置和分层结构 | `./mvnw test`，64→67 个测试 |
| 2026-12-20 | JWT / RBAC 安全审查 | 分析路径编码绕过、预约越权、登录失败锁定、请求体限制、安全响应头 | `PermissionIntegrationTest`、`SecurityHardeningIntegrationTest` |
| 2026-12-20 | 统一错误与日志 | 增加 `@RestControllerAdvice` JSON 异常、Request ID 过滤和 MDC 日志 | 单元测试与 MockMvc 断言 |
| 2026-12-20 | 发布与文档 | 整理 README、接口清单和测试报告 | Git 提交、远程仓库核验 |

### 排错案例：Spring Boot 4 模块化后 Flyway 不生效

- 问题：只加入 `flyway-core` 时应用启动没有执行迁移，最终因数据库缺少表而启动失败。
- AI 参与：对比依赖树，定位 Spring Boot 4 拆分自动配置模块，补充 `spring-boot-starter-flyway` 与 `flyway-mysql`。
- 验证：在本地 MySQL 空库上启动，Flyway 成功执行迁移，并核对表数量与种子用户数。

### 排错案例：Thymeleaf 与 Vue 共存时的路由冲突

- 问题：`SpaForwardController` 使用 `/**/{path}` 时 Spring 抛出路径模式解析异常。
- AI 参与：将匹配规则改为显式的一层、两层路由转发；新增登录、注册、角色首页等前端路由守卫。
- 验证：使用 Playwright 登录学生、教师、管理员并访问主要页面，修复登录后教师落到 403 的问题。

## 2. Vue 实验室预约主流程

| 日期 | 任务 | AI 参与内容 | 验证方式 |
| --- | --- | --- | --- |
| 2026-12-20 | 商城占位页替换为实验室预约 | 生成学生实验室、时段、预约、我的预约；教师审核；管理员预约/资源/公告/规则/用户页面 | 前端构建、页面逐页访问、学生提交→教师审核→学生查看状态的界面闭环 |
| 2026-12-20 | 补齐 API | 新增用户、公告、规则、看板接口，复用原 Service | 后端测试通过，其中新增 `FrontendApiIntegrationTest`（后续测试总数增至 67） |
| 2026-12-20 | 目录与部署 | 将后端迁入 `backend/`，更新 Dockerfile、README 与启动命令 | 从 `backend/` 执行 Maven 测试；JAR 包含 SPA 与 Flyway 迁移 |

### 排错案例：API 登录标识与演示账号不一致

- 问题：后端 API 登录按 `studentNo` 查询，而演示数据展示的是用户名 `admin/t001`。
- AI 参与：定位 `AuthService.tokenLogin` 查询字段，将 README 与 Vue 登录页统一为 `A0001 / T001 / 2023001`。
- 验证：三个账号在公网页面均可登录。

### 排错案例：页面加载时 ECharts 尚未拿到统计数据

- 问题：首次进入看板截图显示全为 0，需要确认是数据接口问题还是前端渲染时序。
- AI 参与：先检查 `/api/v1/admin/stats` 确实返回数据，再在 Playwright 中等待统计卡片加载完成并重新截图。
- 结论：接口正常；截图需要等待数据加载，避免把加载中状态误判为数据错误。

## 3. 冲分阶段：文件上传与数据可视化

| 日期 | 任务 | AI 参与内容 | 验证方式 |
| --- | --- | --- | --- |
| 2026-12-21 | 实验室封面图上传 | 增加 Flyway V3、`Lab.imageUrl`、`FileStorageService`、上传接口和 `/uploads/**` 资源映射 | 上传有效 PNG 返回 URL；伪造图片返回 40001；Playwright 验证上传预览及学生端封面 |
| 2026-12-21 | 文件上传安全 | 大小限制 2MB、JPG/PNG 文件头魔数检查、UUID 文件名、上传目录限制 | `FileStorageServiceTest` 3 个用例通过 |
| 2026-12-21 | ECharts 数据看板 | 引入 ECharts 6，增加折线图、环形图和条形图 | 看板出现 3 个 canvas；公网/本地页面截图检查 |
| 2026-12-21 | 云服务器部署 | 上传新 JAR，Flyway V3 自动迁移；Nginx 上传上限调整为 4MB；补充演示预约数据 | 公网登录、封面加载、接口与页面验证 |

### 排错案例：Docker 前端的 pnpm 依赖

- 问题：直接切换包管理器导致 `pnpm-lock.yaml` 未更新，本地 npm 安装还出现依赖树错误。
- AI 参与：在隔离目录使用 pnpm 9 生成 lockfile 变更，再在 frontend 中用 pnpm 9 重新安装和构建。
- 验证：`pnpm install --frozen-lockfile`、`pnpm build` 成功；Docker Stage 1 使用相同命令。

## 4. Git 与提交记录

- 远程仓库：<https://github.com/whh-6471/lab-reservation-system>
- 采用分阶段提交，保留初始化工程、认证与权限、安全加固、Docker 部署、Vue 实验室改造等过程。
- 本次 Vue 改造、封面上传、ECharts 看板和部署更新已作为新的分阶段提交纳入远程仓库。

## 5. AI 使用声明

AI 工具用于方案讨论、代码草稿生成、排错和文档整理。所有 AI 生成内容都经过以下检查：

1. 业务规则是否与需求一致（预约状态、重复预约、审核、权限归属）；
2. 是否可能泄露密码、JWT、个人身份证信息；
3. 是否通过自动化测试、构建和浏览器页面验证；
4. 是否保持数据库迁移和 Git 提交可复现。

个人信息、数据库密码、JWT 密钥、身份证图片和云服务器登录凭据不会发送给 AI 或写入仓库。
