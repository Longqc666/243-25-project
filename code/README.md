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

按 [database/README.md](../database/README.md) 执行 `database/schema.sql`，可选执行 `database/seed_dev.sql`。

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

开发地址以 Vite 输出为准；`vue/.env.development` 默认把接口指向 `http://localhost:9091`。

## 当前基线能做什么

- 管理员/员工/顾客登录、注册、修改密码；
- 花束 CRUD、图片上传、分页；
- 订单简单 CRUD；
- 管理员/员工/顾客三种前端菜单。

## 已知缺口（改造时不要当成已完成）

- 后端没有 token/session 校验，角色与归属只在本地存储和前端菜单层；
- 密码明文比较，未使用 BCrypt；
- `flower` 没有商家归属、分类、场景、上下架状态；
- `orders` 只有 `flowerName`，没有订单明细、库存流水、状态流水；
- 顾客“购买”在前端直接改库存，再单独下单，无事务、无并发保护；
- 没有后端测试、前端测试和 CI；
- 上传接口没有类型/大小白名单（`application.yml` 已先把上限收到 2MB，仍需代码校验）。

## 改造入口

- 分工、分支命名、PR 与交叉检查：[docs/代码改造分工.md](../docs/代码改造分工.md)
- 需求与用例：[requirements/requirements.md](../requirements/requirements.md)、[requirements/use-cases.md](../requirements/use-cases.md)
- 数据库设计：[database/README.md](../database/README.md)
- 软件设计：[design/README.md](../design/README.md)
