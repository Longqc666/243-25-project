# 花束与库存域 表间关系子图

> 庞延新（victory0703）｜v0.3｜2026-11-22。按main dfa1b211及README D-01～D-06对齐，供林伟翔合并全组关系图。

![花束域表间关系子图](images/bouquet-relations.png)

这张图记录实验二的逻辑表设计。当前运行库沿用 `flower` 和 `employee`，商家外键为 `flower.merchant_id → employee.id`。分类和图片分别保存在 `flower.category`、`flower.image`。查实际建表字段时参照 [基线 DDL](../schema.sql)和 [v2 迁移](../migration_v2.sql)。

图中U为UNSIGNED的排版缩写，实际类型仍为BIGINT UNSIGNED；PK/FK/UK分别标记主键、外键和唯一键。连线从被引用主键接到相应外键行，跨域表只摘录接口字段。

[SVG](images/bouquet-relations.svg)。依据：[本域字典](bouquet.md)、[用户字典](user.md)、[订单字典](order.md)、[流水字典](order-status.md)。图中BIGINT UNSIGNED是本版主外键类型；Mermaid用bigint_unsigned避免空格。灰色为相邻域表。流水v0.3主外键已经同步UNSIGNED；version非外键，本轮按F-01建议采用UNSIGNED。

```mermaid
erDiagram
    user ||--o{ bouquet : seller_fk
    category ||--o{ bouquet : category_fk
    bouquet ||--o{ bouquet_image : bouquet_fk
    bouquet ||--o{ stock_change : bouquet_fk
    bouquet ||--o{ order_item : bouquet_fk
    user {
        bigint_unsigned id PK
        tinyint_unsigned role_id FK
    }
    category {
        bigint_unsigned id PK
        VARCHAR name UK
        INT sort_no
    }
    bouquet {
        bigint_unsigned id PK
        bigint_unsigned seller_id FK
        bigint_unsigned category_id FK
        DECIMAL price
        INT stock_qty
        VARCHAR status
        bigint_unsigned version
        DATETIME created_at
        DATETIME updated_at
    }
    bouquet_image {
        bigint_unsigned id PK
        bigint_unsigned bouquet_id FK
        VARCHAR image_url
        INT sort_no
    }
    stock_change {
        bigint_unsigned id PK
        bigint_unsigned bouquet_id FK
        bigint_unsigned order_id FK
        INT quantity_delta
        INT before_qty
        INT after_qty
    }
    order_item {
        bigint_unsigned id PK
        bigint_unsigned order_id FK
        bigint_unsigned bouquet_id FK
        DECIMAL unit_price
    }
```

| 外键列 | 目标主键 | 类型/可空 | 基数及责任 |
|---|---|---|---|
| bouquet.seller_id | user.id | BIGINT UNSIGNED，非空 | 用户0..N花束，每花束1个发布者；应用验证商家角色及权限 |
| bouquet.category_id | category.id | BIGINT UNSIGNED，非空 | 分类0..N花束，每花束1分类 |
| bouquet_image.bouquet_id | bouquet.id | BIGINT UNSIGNED，非空 | 每图1花束；FK直接允许父花束0..N图，发布操作维护至少1张 |
| stock_change.bouquet_id | bouquet.id | BIGINT UNSIGNED，非空 | 每流水1花束；已对照流水v0.3 |
| order_item.bouquet_id | bouquet.id | BIGINT UNSIGNED，非空 | 已对照订单v0.3及本轮说明修订v0.4；花束0..N历史明细，每明细1花束 |

user.role_id→role.id、seller_profile.user_id→user.id、order_item.order_id→orders.id等不以花束为中心的连线由全组图展示。seller_profile没有独立id，商家详情经user.id读取档案，不在bouquet重复保存店铺名。

本域外键RESTRICT删除，保留历史引用。当前价bouquet.price与历史快照order_item.unit_price分别保存。字段完整长度、默认值和约束以本域字典为准；子图不替代全组relations.md。总体概念ER中图片业务下限应为成功发布1..N，数据库FK图0..N另注明应用保证，供整合时统一。

本期order_item.order_id为非空FK并有UNIQUE(order_id)，只强制至多一条明细；订单与其唯一明细同事务创建并核对后提交，保证至少一条。图中1:1为业务关系，不夸大唯一键对父表下限的能力。
