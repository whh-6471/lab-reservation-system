# RULES

本文件是硬约束。写代码前先读一遍，评审时按条对照。

## 0. 三条基本规则

1. 先读 `docs/` 再写代码，文档没写清的先补文档。
2. 一次只做一个任务，做完验证通过再进下一个。
3. 修改前先说明要动哪些文件，得到确认后再动手。

## 1. 分层规则

| 层 | 只做这些 | 禁止 |
| --- | --- | --- |
| Controller | 接收参数、触发校验、取当前登录人、调用 Service、返回统一响应 | 写业务判断、直接调 Repository、拼 SQL、返回视图名或 HTML |
| Service | 业务规则、状态流转、事务边界、组合多个 Repository | 依赖 `HttpServletRequest`、`HttpSession`、`Model`；直接返回 `Page<Entity>` |
| Repository | 查询、条件更新、必要的原生 SQL | 写业务规则；把结果直接交给 Controller |
| Entity | 映射数据表 | 直接作为接口出参 |
| Form / DTO | 入参结构与校验注解 | 承载查询结果 |
| 前端 | 展示、交互状态、体验层校验 | 承担业务规则；隐藏按钮当作权限控制 |

一条新规则该放哪：**服务端是否必须有机会拒绝？** 是，就写进 Service；只是提示，才留在前端。

## 2. 统一返回格式

所有接口（含健康检查）返回同一结构：

```json
{ "code": 0, "message": "ok", "data": {} }
```

- `code = 0` 表示成功，非 0 表示业务失败。
- 失败时 `data` 为 `null`，`message` 必须是可直接展示给用户的中文。
- 分页数据统一包成 `{ "list": [], "total": 0, "page": 0, "size": 10 }`。
- 禁止返回裸字符串、裸数组、裸对象，也禁止返回 HTML 片段。

## 3. 错误码约定

| code | HTTP | 含义 | 典型场景 |
| --- | --- | --- | --- |
| 0 | 200 | 成功 | |
| 1002 | 401 | 未登录或 Token 无效 | 未携带 Bearer Token、签名错误、Token 过期 |
| 1003 | 403 | 无权限 | 缺少权限点、数据归属不符、账号被禁用 |
| 40001 | 400 | 参数错误 | 必填缺失、格式不对、超出规则（提前天数、时长、人数） |
| 40101 | 401 | 登录凭证错误 | 登录时学号不存在、密码错误；兼容旧接口 |
| 40301 | 403 | 越权 | 兼容旧接口的角色校验 |
| 40401 | 404 | 资源不存在 | 实验室 / 预约 / 用户 id 不存在 |
| 40901 | 409 | 状态冲突 | 时段被占用、重复审核、删除有引用的数据 |
| 41301 | 413 | 请求体过大 | 普通 JSON/文本请求体超过配置上限 |
| 42901 | 429 | 登录尝试过多 | 同一账号连续登录失败达到锁定阈值 |
| 5000 | 500 | 系统异常 | 未捕获异常，统一返回「服务器内部错误」，日志必须有完整堆栈 |

新增错误码必须先加到本表，再在代码里使用，不允许临时编数字。

## 4. 命名规范

| 对象 | 规则 | 示例 |
| --- | --- | --- |
| URL | `/api/v1` + 复数名词，kebab-case；动作用子路径，不用动词开头 | `/api/v1/reservations`、`/api/v1/admin/reservations/{id}/force-cancel` |
| 查询参数 | camelCase | `page`、`size`、`labId`、`reservationDate` |
| JSON 字段 | camelCase | `startTime`、`participantCount` |
| 数据库表 / 列 | snake_case | `reservation`、`reservation_date` |
| Java 类 | PascalCase，后缀表明用途 | `ReservationController`、`ReservationForm`、`ScheduleVO`、`ApiResult` |
| Java 方法 / 变量 | camelCase | `countConflict`、`forceCancel` |
| 常量 | UPPER_SNAKE | `PENDING`、`APPROVED` |
| 枚举值 | 全大写，与数据库存的值一致 | `PENDING`、`IN_USE`、`SCRAPPED` |
| Boolean | 用 `is` / `has` 开头，不用 `flag` | `occupied`、`enabled` |

类名后缀约定：`Form` 入参、`VO` 出参、`PageResult` 分页、`ApiResult` 统一响应。

## 5. 每个接口必须校验权限

API 统一使用 Spring Security 无状态 JWT，Controller 不写角色 `if`：

1. **登录态**：`/api/**`（公开接口除外）必须认证；失败由 `AuthenticationEntryPoint` 返回 HTTP 401 + `code 1002`。
2. **权限点**：Controller 方法使用 `@PreAuthorize("hasAuthority('权限点')")` 声明，权限点来自 `role_permissions`；失败返回 HTTP 403 + `code 1003`。
3. **数据归属**：涉及「我的 / 某人的」数据，Service 必须校验记录归属，不符时抛出 `BizException(403, 1003, ...)`，不能只靠前端不传 id。

补充要求：

- 禁止用「前端隐藏按钮」代替服务端权限，接口必须能独立拦住越权请求。
- 不得在 Controller 中重复书写 `ApiGuard.require*` 一类角色判断，统一交给 Spring Security 与 `@PreAuthorize`。
- 新增或修改接口时，必须同步更新 `docs/03-接口清单.md` 和 `docs/04-权限.md`，否则视为未完成。
- 归属校验写在 Service，不写在 Controller，避免新增入口时漏判。

## 6. 提交前自检

- [ ] 分层没有越界（Controller 无业务、Service 无 Web 对象）
- [ ] 返回体是 `ApiResult`，分页是 `PageResult`
- [ ] 每个接口都有登录 + 权限点 + 归属三层校验
- [ ] 错误码取自第 3 节，没有自创数字
- [ ] 新增接口已补进 `docs/03-接口清单.md`
- [ ] 实体没有直接返回给前端
