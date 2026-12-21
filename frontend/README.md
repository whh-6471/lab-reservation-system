# 实验室预约系统前端

基于 Vue 3 + Vite + Pinia + Vue Router + Element Plus + Axios + ECharts 的单页前端，作为系统的默认主入口，部署在 `/app/` 子路径。

## 运行

```bash
pnpm install --frozen-lockfile
pnpm dev       # http://localhost:5173/app/，/api 代理到 http://localhost:8080
pnpm build     # 产物输出到 dist/
```

如果前端与后端不同源，可在构建时设置 `VITE_API_BASE_URL`，例如：

```bash
VITE_API_BASE_URL=http://localhost:8080 pnpm build
```

生产环境由 Spring Boot 托管，Vite 的 `base` 和 Vue Router 的 history base 均为 `/app/`。构建后将产物复制到后端静态目录：

```bash
pnpm build
rm -rf ../backend/src/main/resources/static/app
mkdir -p ../backend/src/main/resources/static/app
cp -R dist/. ../backend/src/main/resources/static/app/
```

部署后访问 `http://localhost:8080/app/`。`/app/**` 下的前端路由由后端 `SpaForwardController` 回退到 `/app/index.html`。AI 助手由后端 `/api/v1/ai/**` 提供，前端只需要正常登录态，不需要配置模型密钥。

## 认证与权限

- 登录调用 `POST /api/auth/login`，入参为 `studentNo`、`password`；注册调用 `POST /api/auth/register`，入参为 `studentNo`、`nickname`、`password`。
- Vue 登录使用学号 / 工号 / 管理员编号（如 `A0001`、`T001`、`2023001`），不是用户名。演示账号见根目录 `README.md`。
- 登录成功后，Token 和用户信息（含角色、权限点）写入 Pinia 与 `localStorage`；Axios 请求拦截器自动附加 `Authorization: Bearer <token>`。
- 路由守卫读取 `meta.requiresAuth` 与 `meta.roles`；未登录访问受保护页面会跳转 `/app/login?redirect=...`，角色不符会进入 `/app/403`。
- 角色统一规范为 `student`、`teacher`、`admin`，兼容后端返回的 `STUDENT`、`TEACHER`、`ADMIN`。
- 顶部菜单按角色生成：
  - 学生：实验室预约、我的预约
  - 教师：待审核、全部预约
  - 管理员：数据看板、预约管理、实验室管理、设备台账、教室管理、公告管理、规则配置、用户管理
- 响应拦截器遇到 HTTP 401 或业务码 `1002` 时清除登录状态并跳回登录页；登录接口自身的 401 只展示后端错误文案。

## 业务页面

- 学生：实验室列表与封面、实验室详情与时段、预约提交、我的预约、预约详情与审核时间线、取消预约。
- 教师：待审核 / 我审核过的记录、审核通过/驳回、全部预约、预约详情。
- 管理员：ECharts 数据看板（趋势/状态/排行）、预约管理（强制取消/批量取消）、实验室管理（含封面图上传与预览）、设备台账、教室管理、公告管理、规则配置、用户管理。
- AI 助手：全局右下角抽屉，支持智能问答；学生端支持按日期、人数、时段和设备偏好推荐实验室。未配置模型密钥时由后端返回规则回答/规则推荐；模型调用由后端统一代理，前端不保存 API Key。
