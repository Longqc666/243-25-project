# 数据库初始化说明

本目录保存花店系统的数据库基线，供组员本地启动和后续迁移使用。

## 文件

| 文件 | 用途 |
| --- | --- |
| `schema.sql` | 与当前代码实体/Mapper 对齐的 5 张表：`admin`、`customer`、`employee`、`flower`、`orders` |
| `seed_dev.sql` | 本地演示账号与 3 条花束数据，可重复执行（按 username/name 判重） |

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

4. 配置后端连接。不要改仓库里的 `application.yml` 写死密码；复制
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

> 当前代码把密码按明文比较；认证改造（林伟翔负责）会改为哈希存储。演示账号只用于本地开发，不要用于任何真实环境。

## 迁移约定

- `schema.sql` 只表示当前基线，不在其中直接堆新字段。
- 新增字段/表写 `database/migration_vN.sql`，并在 PR 中说明影响的实体、Mapper、接口和测试。
- 迁移脚本必须可重复执行或有明确的版本前置条件；不要写 `DROP DATABASE` 或无条件下删除数据。
- 新字段至少覆盖分工表中的 FR-01/FR-02（商家归属、状态、分类、场景）与 FR-05/FR-07（订单明细、库存流水、状态流水）。
