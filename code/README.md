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

## 当前代码能做什么

- 管理员/员工/顾客登录、注册、修改密码；
- 花束发布与管理（FR-01 / FR-02）：发布默认待上架、编辑、上下架、删除、我的花束；
- 花束检索与详情（FR-03 / FR-04）：组合筛选、排序、分页；
- 图片上传（仅 jpg/jpeg/png、≤2MB、随机文件名）；
- 订单简单 CRUD；
- 管理员/员工/顾客三种前端菜单。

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

## 身份校验现状（C6 合入前）

`CurrentUserProvider` 优先读取请求属性 `CurrentUserProvider.REQUEST_ATTRIBUTE`（由登录拦截器写入）。
在登录鉴权（分工表 C6）合入前，若该属性不存在，会在
`app.auth.dev-header-identity=true`（默认值，仅本地开发）时回退读取
`X-User-Id` / `X-User-Role` 请求头。前端 `utils/request.js` 登录后自动带这两个头。

C6 合入后：把配置改为 `false`，删除 `request.js` 里写身份头的三行，由拦截器解析 token 并写入请求属性即可，
`FlowerService` / `FlowerController` 不需要再改。无论身份来自哪里，业务层都会拿 id 去数据库核对花束归属。

## 已知缺口（改造时不要当成已完成）

- 登录鉴权（C6）尚未合入：后端没有 token/session 校验，当前身份依赖上面的临时请求头；
- 密码明文比较，未使用 BCrypt；
- `orders` 只有 `flowerName`，没有订单明细、库存流水、状态流水（B/C 负责）；
- 顾客“购买”仍在前端直接改库存的旧入口已从花束管理页移除，正式下单由 FR-05 接口替换；
- 前端测试与 CI 尚未建立（C7）。

## 测试与构建

```powershell
cd code/backend
mvn test        # 服务层 12 条 + 接口层 8 条 + 上传 5 条，共 25 条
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
