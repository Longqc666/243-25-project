# 花店系统代码基线

这是从本地 `FlowerShopSystem` 导入的代码基线，按 `code/backend`（Spring Boot）和 `code/frontend`（Vue 3 + Element Plus）分层。**代码是改造起点，不是最终交付**；各模块分工、PR 规则和验收标准见 [代码改造分工](../docs/代码改造分工.md)。

## 目录

```text
code/
├─ backend/                 Spring Boot 3.3.1 + MyBatis + MySQL
│  ├─ pom.xml
│  └─ src/main/
│     ├─ java/com/example/  controller / service / mapper / entity / common
│     └─ resources/         application.yml、mapper XML
└─ frontend/                Vue 3 + Vite + Element Plus
   ├─ package.json
   ├─ src/                  views / router / api / assets
   └─ .env.development
```

## 本地启动

### 1. 初始化数据库

按 [database/README.md](../database/README.md) 依次执行 `database/schema.sql`、`database/migration_v2.sql`。本地演示再执行 `database/seed_dev.sql` 和 `database/seed_demo_v2.sql`。

### 2. 后端

```powershell
cd code/backend
$env:ZK_DB_USERNAME='root'
$env:ZK_DB_PASSWORD='你的本机密码'
mvn spring-boot:run
```

默认端口 `9091`，健康检查：`GET http://localhost:9091/`。

> 不要把真实密码写进 `application.yml`；用环境变量或 `application-local.yml`（已 gitignore）。

### 3. 前端

```powershell
cd code/frontend
npm install
npm run dev
```

开发地址以 Vite 输出为准，`frontend/.env.development` 默认把接口指向 `http://localhost:9091`。

## 登录与角色接口

- `POST /login` 接收 `username`、`password` 和 `role`，响应的 `data` 包含 `token` 与 `user`。角色沿用 `ADMIN`、`EMPLOYEE`（商家）和 `CUSTOMER`。
- 受保护接口使用 `Authorization: Bearer <token>`。后端从会话读取身份和角色，未登录或会话失效返回 HTTP 401，越权返回 HTTP 403。会话在服务端内存保存，有效期为 8 小时，重启后需重新登录。
- `POST /logout` 撤销当前会话。`PUT /updatePassword` 只读请求中的 `password` 与 `newPassword`，按登录身份修改密码，修改后原有会话失效。新建账号保存 BCrypt 哈希，旧账号首次正确登录时迁移。
- 本期使用预置账号。顾客可以检索花束、查看本人订单，商家通过订单明细关联的 `flower.merchant_id` 查看本店订单，管理员可查全部订单。旧订单缺少商家归属时，仅管理员和原顾客可查。新接口通过 `@RequestAttribute(CurrentUser.ATTRIBUTE)` 取登录身份，通过 `@AllowedRoles` 声明角色。
## 当前代码能做什么

- 管理员/员工/顾客登录、注册、修改密码；
- 花束发布与管理（FR-01 / FR-02）：发布默认待上架、编辑、上下架、删除、我的花束；
- 花束检索与详情（FR-03 / FR-04）：组合筛选、排序、分页；
- 图片上传（仅 jpg/jpeg/png、≤2MB、随机文件名）；
- 下单与我的订单（FR-05 / FR-06）：幂等提交、条件扣减库存、订单明细快照；
- 管理员/员工/顾客三种前端菜单，按角色控制路由。

## 花束接口（FR-01 / FR-02）

| 方法 | 路径 | 说明 | 身份 |
| --- | --- | --- | --- |
| POST | `/flower/add` | 发布花束，默认 `OFF_SHELF`，商家归属取当前登录身份 | 商家 |
| PUT | `/flower/update` | 编辑本人花束；状态、归属不接受请求体传值 | 商家 |
| PUT | `/flower/publish/{id}` | 上架本人花束，写 `listed_at` | 商家 |
| PUT | `/flower/unpublish/{id}` | 下架本人花束，历史订单不受影响 | 商家 |
| GET | `/flower/my` | 我的花束，支持花名/状态筛选、分页 | 商家 |
| GET | `/flower/selectPage` | 管理员看全量；商家调用时自动只看本人 | 登录用户 |
| DELETE | `/flower/deleteById/{id}` | 删除；已有订单明细的花束拒绝删除 | 商家/管理员 |

返回统一为 `Result`，业务错误码：`400` 参数/校验失败、`401` 未登录、`403` 越权、
`404` 不存在、`409` 重名/并发冲突/有订单不能删。

校验规则（服务层逐项返回）：花名必填且 ≤100 字；单价 >0、最多两位小数；
可预订数量 0～99999；图片必填且只能是 jpg/jpeg/png；分类/颜色/场景必须在
`FlowerDictionary` 的取值域内（与 `database/README.md` 一致）；最早送达日期不能早于今天；
同一商家下花名不能重复。更新用 `version` 乐观锁，冲突返回 409。

## 身份校验现状

登录拦截器（`com.example.auth.AuthWebConfiguration`）解析 `Authorization: Bearer <token>`，
把 `com.example.auth.CurrentUser` 写入请求属性 `currentUser`。花束接口通过
`CurrentUserProvider` 读取该属性并做角色判断（未登录 401、非商家 403），订单接口直接用
`@RequestAttribute(CurrentUser.ATTRIBUTE)` 取身份，两者都不再信任前端传来的 id。

`app.auth.dev-header-identity` 默认 `false`，只有接口层单测或本机排查时才临时允许
`X-User-Id` / `X-User-Role` 兜底；前端 `utils/request.js` 只发 `Authorization`。
无论身份来自哪里，业务层都会拿 id 去数据库核对花束/订单归属。

## 取消订单（FR-07 / UC-04）

顾客在“我的订单”打开详情并确认，前端发送 `POST /orders/{id}/cancel`，使用登录令牌和请求体 `{"cancelIdempotencyKey":"demo-01"}`。同一标签页内，未收到确定结果时按顾客与订单保留原键。新取消请求只接受北京时间送达日 0:00 前的本人有效订单。同键重试已成功的原订单仍返回首次结果。

### 联调复核（2026-12-14）

在独立 MySQL 8 测试库按上文初始化，运行后端和前端。后端自动化用例运行 `mvn -B -ntp test`，前端运行 `npm run build`。以下为本次额外联调步骤，CI 无需连接 MySQL。

| 操作 | 实测结果 |
|---|---|
| 库存 5，顾客下单 2 束，确认取消，同键再请求 3 次，随后重新下单 | 库存 5 → 3 → 5 → 3，重试不改变库存及首次取消时间，原单保留 |
| 未登录、其他顾客、商家、同一顾客拿已使用的键取消另一单 | 未登录 401，其余 403，无订单数据返回 |
| 送达日当天发起新请求，或在过期后重试原成功请求 | 新请求 409，合法重试仍返回首次结果 |
| 下单后将花束下架再取消 | 回补原数量并保留下架状态 |
| 同一顾客两个登录会话并发取消同一订单，分别用同键、不同键各跑 5 轮 | 每轮仅一条 RELEASE 和一条取消日志，订单取消一次，库存版本仅递增一次 |
| 两笔订单并发回补同一花束，每笔 2 束 | 两条库存流水首尾相接，6 → 8 → 10 |
| 临时库分别在更新花束、插入库存流水、插入状态日志时模拟写入失败 | 每次均整体回滚，取消时间与键为空，移除故障后沿用原键重试成功 |
| Chrome 中阻止一次取消请求，恢复网络、刷新后再次确认 | 沿用原取消键，成功后“已取消”筛选可查 |

## 已知缺口（改造时不要当成已完成）

- 部分旧页面（如订单列表的顾客视角）仍在复用旧接口，交互与新流程未完全统一；
- 取消订单已做双会话与事务回滚联调，下单与取消尚未做负载压测；
- 前端单元测试尚未建立，CI 目前只跑后端 `mvn test` 与前端 `npm run build`。

## 测试与构建

```powershell
cd code/backend
mvn test        # 登录/花束/订单/上传的接口与服务层单测
mvn package

cd ../frontend
npm install
npm run build
```

## 改造入口

- 分工、分支命名、PR 与交叉检查：[docs/代码改造分工.md](../docs/代码改造分工.md)
- 需求与用例：[requirements/requirements.md](../requirements/requirements.md)、[requirements/use-cases.md](../requirements/use-cases.md)
- 数据库设计：[database/README.md](../database/README.md)
- 软件设计：[design/README.md](../design/README.md)
