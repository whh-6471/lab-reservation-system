# 校园交易平台前端

基于 Vue 3 + Vite + Pinia + Vue Router + Element Plus + Axios 的单页前端。

## 运行

```bash
pnpm install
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
rm -rf ../src/main/resources/static/app
mkdir -p ../src/main/resources/static/app
cp -R dist/. ../src/main/resources/static/app/
```

部署后访问 `http://localhost:8080/app/`。`/app/**` 下的前端路由由后端 `SpaForwardController` 回退到 `/app/index.html`。

## 认证与权限

- 登录调用 `POST /api/auth/login`，入参为 `studentNo`、`password`；注册调用 `POST /api/auth/register`，入参为 `studentNo`、`nickname`、`password`。
- 登录成功后，Token 和用户信息（含角色、权限点）写入 Pinia 与 `localStorage`；Axios 请求拦截器自动附加 `Authorization: Bearer <token>`。
- 路由守卫读取 `meta.requiresAuth` 与 `meta.roles`；未登录访问受保护页面会跳转 `/app/login?redirect=...`，角色不符会进入 `/app/403`。
- 角色会统一规范为 `student`、`teacher`、`admin`、`super_admin`，兼容后端返回的 `STUDENT`、`ADMIN`、`SUPER_ADMIN` 等写法。
- 顶部菜单按角色生成：学生显示「我的商品」「我的订单」；管理员与超级管理员显示「商品审核」「用户管理」；超级管理员额外显示「权限配置」。
- 响应拦截器遇到 HTTP 401 或业务码 `1002` 时清除登录状态并跳回登录页；登录接口自身的 401 只展示后端错误文案。

## 业务页面说明

当前后端只实现了认证、实验室预约与资源接口，尚未提供商品、订单、商品审核、用户管理和权限配置接口。本前端已完成这些页面的路由、角色守卫和菜单，并以占位页呈现；后续接入对应接口后可直接替换页面内容。
