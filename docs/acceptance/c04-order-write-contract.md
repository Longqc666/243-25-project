# C04 下单写入契约核对（订单合计顺序与库存流水字段）

> 2026-12-13 · 角色 C（庞延新）｜对应 [Issue #18](https://github.com/Longqc666/243-25-project/issues/18) 的 C04｜核对对象：`main@5c91840`（含 [PR #28](https://github.com/Longqc666/243-25-project/pull/28) 合并的单模块 `0cf398c`）
> 结论基于静态阅读 + 本地 MySQL 8.0.36 的 SQL 契约探测，**未运行下单接口**。

## 1 两个待确认项的结论

| 编号 | 项 | 结论 | 依据 |
|---|---|---|---|
| C04-a | 订单合计的写入顺序 | **已满足**：先在内存用「成交单价 × 数量」算出金额，写入订单头时带上 `totalAmount`，订单明细复用同一个 `amount`；不存在「先写头、后补金额」的中间态 | `OrderService.placeOrder`：`BigDecimal amount = unitPrice.multiply(quantity)` → `order.setTotalAmount(amount)` → `insertOrder` → `item.setAmount(amount)` → `insertItem` |
| C04-b | M13 参数表缺花束与操作者 | **文档侧已补、代码侧仍缺**：协作图 M13 已补 `flowerId`、`operatorId`（与顺序图 v0.3 的 N8 一致）；但 `OrderMapper.xml` 的库存流水 INSERT 只写 `flower_id, order_id, delta, reason, created_at`，缺 v2 迁移要求的 `change_type`、`before_qty`、`after_qty`、`operator_id` | 见下节实测 |

## 2 数据库契约实测

在本地 MySQL 8.0.36（`FlowerShopSystem`，已执行 `schema.sql` + `migration_v2.sql`）按 PR #28 的列清单执行：

```sql
INSERT INTO stock_change (flower_id, order_id, delta, reason, created_at)
VALUES (4, NULL, -1, 'probe', NOW(6));
```

实际返回：

```
ERROR 1364 (HY000): Field 'change_type' doesn't have a default value
```

`information_schema` 确认 `stock_change` 的 `change_type`、`before_qty`、`after_qty`、`operator_id` 四列均为 `NOT NULL` 且无默认值，因此按当前 SQL 写入必然失败——这与 v2 迁移里 `ck_stock_change_qty`（`after_qty = before_qty + delta`）和 `ck_stock_change_type`（`RESERVE` / `RELEASE` / `ADJUST` 的取值与 `delta` 方向）的约束一致，属于漏写字段，不是约束过严。

## 3 待办（B）

1. `OrderMapper.xml` 的库存流水 INSERT 补齐 `change_type`、`before_qty`、`after_qty`、`operator_id`，并与 `Bouquet.reserve/release` 的扣减、回补保持一致；
2. 补充下单/取消的事务回归（成功提交、任一步失败整笔回滚），覆盖 M13 的 `fingerprint`（同订单同类型流水唯一）；
3. 上述完成后，本记录的 C04-b 才能真正结案；C04-a 已可结案。

## 4 边界

- 本次只核对 SQL 写入契约与 Java 层的金额顺序，**未启动后端、未调用 `/flower` 或下单接口**；
- 未覆盖并发、取消回补与订单归属校验——那三项属于 D 的取消模块验收（目前 `OrderService` 尚无 `cancelOrder`，见 Issue #21 分工）。
