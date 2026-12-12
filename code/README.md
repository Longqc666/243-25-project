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

## 改造入口

- 分工、分支命名、PR 与交叉检查：[docs/代码改造分工.md](../docs/代码改造分工.md)
- 需求与用例：[requirements/requirements.md](../requirements/requirements.md)、[requirements/use-cases.md](../requirements/use-cases.md)
- 数据库设计：[database/README.md](../database/README.md)
- 软件设计：[design/README.md](../design/README.md)
