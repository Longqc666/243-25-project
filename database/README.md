# 数据库初始化说明

本目录保存花店系统的数据库基线，供组员本地启动和后续迁移使用。

## 文件

| 文件 | 用途 |
| --- | --- |
| `schema.sql` | 与当前代码实体/Mapper 对齐的 5 张表：`admin`、`customer`、`employee`、`flower`、`orders` |
| `migration_v2.sql` | 在基线上扩充花束、订单头、订单明细及两类流水 |
| `seed_dev.sql` | 本地演示账号与 3 条花束数据，可重复执行（按 username/name 判重） |
| `seed_demo_v2.sql` | v2 演示花束：7 条可售（覆盖下拉里全部颜色）+ 1 条售罄样本，可重复执行（按 name 判重），需先执行迁移 |

## 初始化步骤

1. 确认本机 MySQL 8.0 已启动。
2. 执行建库建表：

   ```powershell
   mysql -uroot -p < database/schema.sql
   ```

3. 可选：导入演示账号：

   ```powershell
   mysql -uroot -p < database/seed_dev.sql
   ```

4. 可选：导入 v2 演示花束（先完成下方「v2 迁移」再执行，否则没有新字段）：

   ```powershell
   mysql -uroot -p < database/seed_demo_v2.sql
   ```

   导完检索页能看到 7 条花束；`红玫瑰·典藏款` 库存为 0，用于演示"已售罄只出现在详情页"。

5. 配置后端连接。不要改仓库里的 `application.yml` 写死密码；复制
   `code/backend/src/main/resources/application-local.yml.example` 为
   `application-local.yml`，填写本机密码，或以环境变量注入：

   ```powershell
   $env:ZK_DB_USERNAME='root'
   $env:ZK_DB_PASSWORD='你的密码'
   $env:ZK_DB_URL='jdbc:mysql://localhost:3306/FlowerShopSystem?useUnicode=true&characterEncoding=utf-8&allowMultiQueries=true&useSSL=false&serverTimezone=GMT%2b8&allowPublicKeyRetrieval=true'
   ```

## 演示账号（仅本地）

| 角色 | 账号 | 密码 |
| --- | --- | --- |
| 管理员 | `BOSS` | `boss` |
| 员工 | `staff` | `123456` |
| 顾客 | `customer` | `123456` |

> 演示账号的初始数据保存 BCrypt 哈希，登录密码沿用上表。已初始化的旧库保留原账号，首次使用正确密码登录后会迁移为 BCrypt。演示账号只用于本地开发。

## 迁移约定

- `schema.sql` 只表示当前基线，不在其中直接堆新字段。
- 新增字段/表写 `database/migration_vN.sql`，并在 PR 中说明影响的实体、Mapper、接口和测试。
- 迁移脚本必须可重复执行或有明确的版本前置条件；不要写 `DROP DATABASE` 或无条件下删除数据。
- 新字段至少覆盖分工表中的 FR-01/FR-02（商家归属、状态、分类、场景）与 FR-05/FR-07（订单明细、库存流水、状态流水）。


### v2 迁移与恢复

暂停本地后端写入。新环境先执行基线，已有基线的环境从备份步骤开始。在项目根目录运行，密码由客户端交互输入。

```powershell
mysql -u root -p -e "SOURCE database/schema.sql"
mysqldump -u root -p --databases FlowerShopSystem --result-file=before-migration-v2.sql
mysql -u root -p -e "SOURCE database/migration_v2.sql"
```

在独立开发实例上核对两种路径。第一种先从空库初始化基线再迁移。第二种先导入 `seed_dev.sql`、保留一条旧订单再迁移，核对原订单与花束仍在、旧花束默认下架。重复执行同一迁移，核对列、表和记录数量保持一致。DDL 会逐条提交。中断后先确认失败原因，再重跑完整脚本。若需要撤销，在另一实例从迁移前备份恢复并核对记录，再切换连接。迁移后的新增数据需要单独导出保留。

### 共享字段

| 模块 | 对齐内容 |
| --- | --- |
| 花束 | 商家由当前认证服务映射到 `employee.id`。发布默认 `OFF_SHELF`，上架操作写 `listed_at`。旧花束保留原库存与价格，补归属后由商家决定上架。颜色、场景、节日及最早送达日可以为空。 |
| 订单 | 旧字段保留，`order_no IS NOT NULL` 标识 v2 订单。新流程沿用 `customerId`，新字段通过 Mapper 映射到对应 Java 属性。MySQL 键按代码分工表在顾客内唯一，服务层仍需核对当前顾客、目标订单及原请求。 |
| 库存 | `RESERVE` / `RELEASE` 分别记录扣减、回补，单个订单每类至多一条。商家调整为 `ADJUST`，不关联订单。下单和取消的原子更新由相应服务实现。 |

### 字段值域

检索、发布和详情共用同一套取值，避免自由输入与存量数据对不上。`code/frontend/src/views/Search.vue` 的颜色下拉按本表生成；新增取值要同时改这里、迁移脚本和前端选项。

| 字段 | 允许值 | 约束来源 |
| --- | --- | --- |
| `flower.status` | `ON_SHELF`、`OFF_SHELF` | `ck_flower_status` |
| `flower.color` | `红色`、`白色`、`黄色`、`粉色`、`紫色`、`蓝色`、`橙色`，统一存全称 | 本约定 + 前端下拉 |
| `flower.category` | 花材名（玫瑰、百合、向日葵、郁金香…），可为空 | 本约定 |
| `flower.occasion` | 场景词（表白、道歉、祝福、生日、纪念日…），可为空 | 本约定 |
| `orders.status` | `VALID`、`CANCELLED`、`COMPLETED` | `ck_orders_v2_header` |
| `stock_change.change_type` | `RESERVE`、`RELEASE`、`ADJUST` | `ck_stock_change_type` |
| `order_status_log.to_status` | `VALID`、`CANCELLED` | `ck_order_status_log_transition` |

检索对 `flower.color` 用 `LIKE` 做包含匹配，输入「红」也能命中「红色」；但发布和存量数据必须按全称写入，否则输入「红色」筛不到存成「红」的记录。检索只返回 `status = 'ON_SHELF' AND stock > 0` 的花束，库存为 0 视为售罄、不进入列表，详情页才显示状态。

`earliest_delivery_date` 是为 UC-03 与 UC-06 共用日期来源预留的可空字段。Q-03 定稿前无配置的详情显示“待确认”。B、D 接入前按上述字段映射，并确认组内设计中全局请求键与代码分工中顾客内请求键的差异。
