# UC-03 预订下单协作图与消息对应 v0.2（待复核）

> 第25组 · 实验三 · 角色 C（庞延新）｜任务 [#18](https://github.com/Longqc666/243-25-project/issues/18)
> 基线：[B 顺序图 v0.2](../sequence/place-order.md)（[顺序图修订提交 e765962](https://github.com/Longqc666/243-25-project/commit/e765962dfd2af1a19aa7cbd7075fe4797f7183b4)）。本稿仅做模型静态核对，未运行程序、未获组员复核。

![UC-03 预订下单协作图 v0.2](place-order-collaboration-v0.2.png)

## 1 对象和版本变化

仍为顾客、`OrderService`、`Bouquet`、`Order`、`OrderItem`、`StockChange`、`OrderStatusLog` 七个对象。顾客是外部参与者，不额外绘制 `User`。M2、M3、M5 为 `OrderService` 自身消息；M12 为 `OrderItem` 自身消息。M4、M7、M8、M9、M15 为虚线返回。

- M1、M3、M4 的职责未变；M2 只检查登录身份和幂等键是否提供。
- 新增 M5：仅在查不到首单时，校验数量、日期、履约方式。旧 M5–M14 顺延为 M6–M15。
- M6 增加 `expectedVersion`，条件扣减成功后递增版本；版本冲突走 E5。

## 2 消息对应表

下表照录 B 的 v0.2 消息定义；尚未解决的跨图差异不擅自改写，列在第 4 节。

| 编号 | 发送者 → 接收者 | 操作 | 参数 | 返回 | 对应需求 / 异常 |
|---|---|---|---|---|---|
| M1 | 顾客 → `OrderService` | `placeOrder(...)` | customerId、bouquetId、quantity、deliveryDate、fulfillmentType、idempotencyKey | 订单（订单号、状态、金额） | FR-05 |
| M2 | `OrderService` → 自身 | 基本校验 | 登录身份、幂等键是否提供 | 通过 / 拒绝 | FR-08 |
| M3 | `OrderService` → 自身 | 按幂等键查已有订单 | idempotencyKey | 已有订单 / 空 | A1、NFR-02 |
| M4 | `OrderService` → 顾客 | 返回首次订单 | orderNo、status、totalAmount | — | A1 |
| M5 | `OrderService` → 自身 | 业务校验 | 数量 1—99、日期在可订窗口、履约方式合法 | 通过 / 拒绝 | E1、Q-02、Q-03 |
| M6 | `OrderService` → `Bouquet` | `reserve(qty, expectedVersion)` | quantity、expectedVersion（读取时的版本） | 成功 / 失败 | FR-05、B-05 |
| M7 | `Bouquet` → `OrderService` | 失败返回 | 原因：库存不足 / 版本冲突 | — | E2、E5 |
| M8 | `OrderService` → 顾客 | 拒绝下单 | 提示文本 | — | E2、E5 |
| M9 | `Bouquet` → `OrderService` | 成功返回 | afterQty（扣减后剩余量，version+1） | — | B-05 |
| M10 | `OrderService` → `Order` | `«create»` 新订单 | customerId、orderNo、totalAmount、deliveryDate、fulfillmentType | `Order` 实例（状态：有效） | FR-05 |
| M11 | `OrderService` → `OrderItem` | `«create»` 新建明细 | bouquetId、quantity、unitPrice（快照） | `OrderItem` 实例 | FR-05、B-08 |
| M12 | `OrderItem` → 自身 | `calculateAmount()` | — | amount = quantity × unitPrice | B-08 |
| M13 | `OrderService` → `StockChange` | `record(...)` | changeType=下单扣减、quantityDelta=-qty、beforeQty、afterQty、orderId | 流水记录 | B-05、G3 |
| M14 | `OrderService` → `OrderStatusLog` | `record(...)` | orderId、fromStatus=null、toStatus=有效、operatorId | 状态日志 | B-06、G3 |
| M15 | `OrderService` → 顾客 | 返回订单号 | orderNo | — | FR-05 |

## 3 关键路径和事务

- 正常：M1 → M2，通过后 M3 未命中 → M5 → M6 → M9–M15。M6 与 M10–M14 同事务，提交后才返回。
- A1：M1 → M2 → M3 合法命中 → M4，不走 M5–M14，不重复扣库存或写日志。按活动图口径，比对顾客与原请求，再返回首单；该校验在 B 的 M3/M4 中还未写明。
- E2 / E5：若已走到扣减，M6 失败 → M7 → M8；若 D3 已发现下架或余量不足，可以先返回 E2。失败方无持久化写入，其他成功事务的扣减保留。
- E1 / E6：E1 的业务参数拒绝对应 M5，D1/D2 的检查另按活动图说明；不新增返回消息编号。任一步持久化失败整体回滚，不留部分记录（E6）。

## 4 提交评审前的待确认项

| 编号 | 当前状态 | 待确认 |
|---|---|---|
| C01 | 已同步基本校验、判重、新请求业务校验的先后顺序 | M3 命中后是否明确核验顾客和原请求；A2 取消重放时类图 §4.2 与状态图 R3/R4 的归属校验口径不同 |
| C02 | 已同步 M6 的 expectedVersion；M9 说明版本递增 | 扣减时校验仍上架、余量满足；单价与扣减用同一次读取版本 |
| C03 | 已区分失败方无写入与全局库存 | E1 未单独画返回消息；E6 在事务说明中表达，不声称已做程序测试 |
| C04 | 仍忠实保留顺序图 v0.2 的 M10–M15 | 明确订单金额与明细计算的先后、M13 流水字段，以及 M15 返回订单号还是完整订单结果 |

详见 [六场景走查](../walkthrough.md)。本版为 AI 辅助修订，实际本人核对、组员意见及提交 SHA 按发生情况补记。
