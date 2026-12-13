# UC-03 预订下单 —— 顺序图说明（v0.4）

> 实验三 · 软件设计 ｜ 原模型负责人 B：何奕佳 ｜ v0.4 · 2026-12-13（沿用 v0.3 消息基线）
> 依据：[`design/README.md`](../README.md) 第 4.2 节操作契约、4.3 状态规则、4.5 场景 S1/S2；[UC-03](../../requirements/uc-03-place-order.md) v0.2；[订单字典](../../database/schema/order.md) v0.5、[花束字典](../../database/schema/bouquet.md) v0.3
> 文件：[可编辑 draw.io 图源](place-order-v0.4.drawio) · [PNG 导出图](place-order-v0.4.png)
> **全部为设计推演，未运行程序**；异常与备选分支只约定系统应返回什么，不代表已通过测试。

![UC-03 预订下单顺序图 v0.4](place-order-v0.4.png)

## 1 参与对象

| 图中对象 | 类型 | 类图来源 | 说明 |
|---|---|---|---|
| 顾客 | 参与者 | — | 外部角色，不新增类 |
| `OrderService` | 应用服务 | 类图 4.1 | 事务边界与幂等 |
| `Bouquet` | 实体 | 类图 4.1 | 可预订数量、条件扣减（含版本） |
| `Order` | 实体 | 类图 4.1 | 订单状态与金额 |
| `OrderItem` | 实体 | 类图 4.1 | 数量与单价快照 |
| `StockChange` | 实体 | 类图 4.1 | 库存变化留痕 |
| `OrderStatusLog` | 实体 | 类图 4.1 | 状态流转留痕 |

图中**没有**新增类图中不存在的对象（未引入边界类或仓储类）；`«create»` 是构造消息，表示创建 `Order` / `OrderItem` 实例，不是新增操作。

## 2 消息表

| 编号 | 发送者 → 接收者 | 操作（与类图同名） | 参数 | 返回 | 对应 FR / 异常 |
|---|---|---|---|---|---|
| M1 | 顾客 → `OrderService` | `placeOrder(...)` | customerId、bouquetId、quantity、deliveryDate、fulfillmentType、idempotencyKey | 正常返回见 M15；合法重放返回见 M4 | FR-05 |
| M2 | `OrderService` → 自身 | 基本校验 | 登录身份、幂等键是否提供 | 通过 / 拒绝 | FR-08 |
| M3 | `OrderService` → 自身 | 按幂等键查订单，核验归属与原请求参数 | idempotencyKey、当前 customerId、原请求的花束/数量/日期/履约方式 | 首单（归属与参数一致）/ 不匹配 / 空 | A1、NFR-02、NFR-03 |
| M4 | `OrderService` → 顾客 | 返回首次订单（仅当归属与参数一致） | orderNo、status、totalAmount | — | A1 |
| M4′ | `OrderService` → 顾客 | 键存在但归属或参数不符：拒绝 | 提示文本 | — | 沿用 M4 的派生编号；不返回订单信息 |
| M5 | `OrderService` → 自身 | 业务校验 | 数量 1—99、日期在可订窗口、履约方式合法 | 通过 / 拒绝 | E1、Q-02、Q-03 |
| M6 | `OrderService` → `Bouquet` | `reserve(qty, expectedVersion)` | quantity、expectedVersion（读取时的版本） | 成功 / 失败 | FR-05、B-05 |
| M7 | `Bouquet` → `OrderService` | 失败返回 | 原因：库存不足 / 版本冲突 | — | E2、E5 |
| M8 | `OrderService` → 顾客 | 拒绝下单 | 提示文本 | — | E2、E5 |
| M9 | `Bouquet` → `OrderService` | 成功返回 | afterQty（扣减后剩余量，version+1） | — | B-05 |
| M10 | `OrderService` → `Order` | `«create»` 新订单 | customerId、orderNo、totalAmount、deliveryDate、fulfillmentType | `Order` 实例（状态：有效） | FR-05 |
| M11 | `OrderService` → `OrderItem` | `«create»` 新建明细 | bouquetId、quantity、unitPrice（快照） | `OrderItem` 实例 | FR-05、B-08 |
| M12 | `OrderItem` → 自身 | `calculateAmount()` | — | amount = quantity × unitPrice | B-08 |
| M13 | `OrderService` → `StockChange` | `record(...)` | changeType=下单扣减、flowerId（花束）、operatorId（操作者）、quantityDelta=-qty、beforeQty、afterQty、orderId | 流水记录 | B-05、G3 |
| M14 | `OrderService` → `OrderStatusLog` | `record(...)` | orderId、fromStatus=null、toStatus=有效、operatorId | 状态日志 | B-06、G3 |
| M15 | `OrderService` → 顾客 | 返回订单号 | orderNo | — | FR-05 |

## 3 分支与守卫

**正常路径（M1 → M2 → M3 未命中 → M5 通过 → M6 成功 → M9—M14 → M15）**
校验通过、库存扣减成功，按"订单 → 明细 → 库存流水 → 状态日志"的顺序写入，最后返回订单号。

**合法重放（M3 命中且核验一致 → M4，外层 `alt` 第一支）**
同一 `idempotencyKey` 的重复提交在**业务校验与库存扣减之前**被判重命中，直接返回首次订单，不再执行 M5—M14。差别在于：既不校验库存、也不扣减、不新增订单，且**不因当前库存为 0 或日期已过窗口而改判失败**（对应 UC-03 A5、AC-UC03-09）。

**命中但不匹配（M3 → M4′，外层 `alt` 第二支）**：同一个键被换顾客、换数量或换日期重放时，M3 的核验不通过，**不返回订单信息**，只提示请求键复用/无权，且不产生任何写入。这一条对应实验二 21 组互评的 R-04，v0.2 之前只写在订单表说明里，本版补进图内。

**扣减失败（M6 → M7 → M8，内层 `alt` 的失败支）**
`reserve` 的条件更新未命中，表示库存不足（E2）或版本冲突（E5）。此时**不生成订单与明细、不写流水与日志**，库存保持原值，向顾客返回可定位的失败提示。与正常路径的差别在于：`Order`、`OrderItem` 两条构造消息根本不会发出。

> 外层 `alt` 三个守卫互斥。只有未命中才执行 M5、M6；M5 失败返回 E1，结束处理。内层 `alt` 将 M7/M8 与 M9–M15 分开，只有扣减成功才进入写入流程。

## 4 事务边界与写入顺序

- M6 的 `reserve` 与 M10—M14 的写入在**同一事务**内：任一步失败（含 E2、E5、E6）整笔回滚，不留下"有订单无明细"或"扣了库存无订单"的中间态。
- 写入顺序：`Bouquet.reserve` → `Order` → `OrderItem` → `StockChange` → `OrderStatusLog`。先扣库存再建订单，让并发争抢在最早一步失败退出。
- `reserve` 以读取到的 `expectedVersion` 作为条件（与花束域 `bouquet.version` 一致）：版本不匹配即视为并发冲突（E5），不拿旧报价继续写单。

## 5 与类图、数据库的对齐

- 消息名与 `design/README.md` 4.2 的操作表一致：`placeOrder`、`reserve`、`record`、`calculateAmount`；异常编号沿用 E1、E2、E5、A1。
- 属性与 `orders`、`order_item` 字段对应：`totalAmount` ↔ `orders.total_amount`，`unitPrice` ↔ `order_item.unit_price`，`afterQty` ↔ `stock_change.after_qty`。
- `expectedVersion` ↔ `bouquet.version`：下单扣减同时递增版本，与实验二 S1 走查的条件更新一致。
- 本期一单一花束：图中只发一次 `«create» OrderItem`，与 `UNIQUE(order_id)` 一致。

## 6 待确认与已知简化

| 项 | 当前处理 | 若变更的影响 |
|---|---|---|
| 订单号生成 | 图中只体现"返回 orderNo"，不写算法 | 若课程要求规则，补到 M10 参数说明 |
| 送达日期窗口 | 只写"校验日期合法性"，不写死天数（Q-03 未定稿） | E1 分支与 S1 给定数据需同步 |
| 并发争抢的失败表现 | 归入 E5，与 E2 共用 M7/M8 | 若需区分提示文案，M7 拆两条 |
| 取消流程 | 由 D 的订单状态图和 UC-04 用例覆盖 | — |

## 变更记录

| 版本 | 日期 | 内容 | 修改人 |
|---|---|---|---|
| v0.1 | 2026-11-30 | 初稿：M1—M14、alt/opt 两个组合片段、三条路径说明与事务边界 | 何奕佳 |
| v0.2 | 2026-12-02 | 按 C 的协作图提问修订：把"业务校验"移到幂等判重之后（与 UC-03 第 3 步一致，避免跨天重试被 E1 拒绝），`reserve` 增加 `expectedVersion`，消息重编号为 M1—M15 | 何奕佳 |
| v0.3 | 2026-12-08 | 按 C 复核意见补 A1 的归属与原请求参数核验：M3 扩为"查订单 + 核验"，M4 限定"仅一致时返回"，另加注释框说明不匹配时的拒绝口径（不新增消息编号） | 何奕佳 |
| v0.4 | 2026-12-13 | 顾客使用人形参与者。规范生命线、自调用、互斥分支和创建消息。M13 与协作图参数表对齐。 | 图版整理，沿用何奕佳 v0.3 模型 |
