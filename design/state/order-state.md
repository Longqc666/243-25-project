# 订单状态图与状态规则（实验三 · D）

> 鲜花预订与交易平台 · 第 25 组
> 版本：v0.1（2026-12-01）　主责：林伟翔（D）　交叉检查：庞延新（C）
> 基线：[`main@b6b6aae`](https://github.com/Longqc666/243-25-project/commit/b6b6aae0a96423db97579e7d5bee098f0e8f857e)。依据[建模约定](../README.md) §4.1—§4.3、[类图与操作契约](../class/class-model.md) §4.2/§4.3、[UC-04 取消订单](../../requirements/uc-04-cancel-order.md)及[订单表数据字典](../../database/schema/order.md)。
> 图源：`order-state-v0.1.drawio` ｜ 导出：`order-state-v0.1.png`
> 检查状态：待庞延新在 [Issue #19](https://github.com/Longqc666/243-25-project/issues/19) 复核。场景均为设计推演，未运行程序。

## 1 范围与状态集合

本图只描述 `Order` 这一实体在本轮设计（UC-03 下单 / UC-04 取消）内的生命周期。范围外（支付、退款、物流、评价、商家拒单、订单完成流转）不建模。

| 状态 | 是否本期可流转 | 说明 |
|---|---|---|
| （初始 pseudostate） | — | 尚未创建订单实例 |
| `有效` | 是 | 下单成功后的唯一初始业务状态；占用库存，可被本人取消 |
| `已取消` | 是（终态） | 取消成功后的状态；只改状态不删除记录，历史可查 |
| `已完成` | **否，仅占位** | 数据库与展示保留取值，本期不设计任何进入它的迁移（D-03） |

依据：`design/README.md` §4.3 状态表、数据库 `orders.status CHECK ∈（有效/已取消/已完成）`（订单域 v0.5）。

## 2 状态图

![Order 状态图 v0.1](order-state-v0.1.png)

实线箭头表示合法迁移，标注按“事件 [守卫] / 动作”阅读。虚线用于状态不变的请求路径，包括拒绝与合法重放。

## 3 合法迁移（T1—T2）

| 编号 | 当前状态 | 事件 | 守卫 | 动作 | 目标状态 | 对应类操作 |
|---|---|---|---|---|---|---|
| **T1** | （初始） | 创建订单 | 新请求通过身份及业务校验，且 `Bouquet.reserve(qty)` 扣减成功 | 写 `Order`（状态=有效）、`OrderItem`（含单价快照与行金额）、`StockChange`（下单扣减）、`OrderStatusLog`（`fromStatus=null` → 有效） | 有效 | `OrderService.placeOrder`、`Bouquet.reserve`、`OrderItem.calculateAmount`、两类记录的 `record` |
| **T2** | 有效 | 取消订单 | ① 已登录顾客拥有目标订单，`Order.isOwnedBy(customerId)` 为真。② `Order.isCancellable(now)` 为真，状态为有效且 `now` 严格早于送达日期 0:00。③ 取消键尚未使用 | `Order.cancel(customerId, now)` 置已取消并记录 `cancelledAt`。服务随状态更新保存取消键，编排按原数量回补、递增 `version` 并追加两类记录 | 已取消 | `OrderService.cancelOrder`、`Order.cancel`、`Bouquet.release`、两类记录的 `record` |

T1、T2 的动作集合均在**同一事务**内提交：T1 的顺序为 `reserve → Order → OrderItem → StockChange → OrderStatusLog`；T2 的顺序为 `Order.cancel → Bouquet.release → StockChange → OrderStatusLog`。T2 的 `release` 成功后 `bouquet.version` 递增，与 S3/S4 走查的“version 11→12”一致；T1 的 `reserve` 同样在成功扣减后递增。任一步失败整体回滚，不出现“有订单无明细”“扣了库存无订单”“已取消但未回补”的中间态（E6）。

## 4 拒绝与重放路径（R1—R6）

先校验登录身份和角色，再对目标订单执行归属核验。使用取消键识别已提交的请求。仅在顾客和目标订单均与首次请求相同，且首次取消成功提交后，才可返回首次结果（R4）。匹配成功后直接返回结果，当前状态与时限守卫仅用于新请求。此处是为落实 NFR-02/NFR-03 并回应走查 C01 的拟对齐口径。UC-04 和类图 v0.1 当前写成命中后跳过归属检查，待 A、C 在 #16/#19 确认并同步用例、类图和建模约定。

| 编号 | 当前状态 | 事件 | 触发条件 | 处理 | 状态与库存 | 对应异常 |
|---|---|---|---|---|---|---|
| **R1** | 任意或订单不存在 | 取消订单 | 未登录、角色不符、目标订单不存在或 `isOwnedBy` 为假 | 统一提示“订单不存在或无权操作”，不给出原顾客、订单或首次结果 | 请求无写入 | E3 |
| **R2** | 有效或已完成占位 | 新请求 | `isCancellable(now)` 为假，例如抵达送达日期 0:00 或状态不可取消 | 拒绝并说明当前不可取消 | 请求无写入 | E4 |
| **R3** | 任意 | 取消键已存在 | 键命中记录的顾客或目标订单与本请求不匹配 | 拒绝并使用统一提示，无首次结果和关联订单信息 | 请求无写入 | E3 |
| **R4** | 已取消 | 同键重试 | 当前顾客、目标订单和取消键与已成功的首次取消匹配 | 返回首次订单号、状态和取消时间 | 请求无写入 | A2 |
| **R5** | 已取消，或并发中由有效变为已取消 | 新键重复取消或并发条件更新未命中 | 订单已取消，或以 `status=有效` 更新时影响 0 行 | 新键提示订单已取消。同键条件更新未命中时重新核对已提交结果，匹配走 R4 | 失败请求不再回补、不追加记录 | E4/E5 |
| **R6** | 有效 | T2 事务失败 | 回补、追加流水/日志或提交失败 | 整体回滚。故障解除后可用原请求重试 | 订单保持有效，本请求的取消时间、取消键、库存、版本和日志变更全部回滚 | E6 |

若另一请求的取消事务成功，最终状态与库存以该成功事务为准。R5 的并发失败方不会制造第二次业务效果。

## 5 非法迁移（I1—I4）

本期不存在进入这些目标状态的合法路径；请求一律拒绝，状态与库存不变。

| 编号 | 当前状态 | 请求 | 判定 | 处理依据 |
|---|---|---|---|---|
| **I1** | 已取消 | 恢复为有效 | 非法迁移 | 已取消为终态；`Order.cancel` 只做“有效 → 已取消”单向条件更新，无反向操作 |
| **I2** | 已取消 | 置为已完成 | 非法迁移 | 本期无进入“已完成”的迁移（D-03，仅占位） |
| **I3** | 已完成（占位） | 取消 | 非法 | 本期不产生该状态；若将来引入，需补 `isCancellable` 的守卫与走查 |
| **I4** | 有效 | 直接置为已完成 | 非法迁移 | 同 I2：本期不设计完成流转 |

补充：`OrderStatusLog.record` 要求 `fromStatus ≠ toStatus`，从数据库侧再挡一次“状态未变却写日志”的无效记录。

## 6 守卫与动作的落点对照

| 守卫 / 动作 | 类操作 | 数据库约束 | 走查 |
|---|---|---|---|
| 操作人是订单顾客、重放请求匹配首次顾客及目标订单 | `OrderService.cancelOrder`、`Order.isOwnedBy(customerId)` | 按登录顾客核对 `orders.customerId`，并确认命中取消键的订单与目标订单一致。同一顾客用同一键请求另一笔订单时走 R3，不返回首次结果 | S4、S5 |
| 当前状态=有效 且 未超过可取消时限 | `Order.isCancellable(now)` | `orders.status` CHECK；`orders.delivery_date`（时限口径“送达日期 0:00 前”，§4.8 待确认项） | S3、S4 |
| 取消键未处理过 | `OrderService.cancelOrder` 第 2 步判重 | 运行库 `orders` 表按 `UNIQUE(customerId, cancel_idempotency_key)` 判重，同一顾客的同一取消键只能对应一笔订单 | S4 |
| 置已取消并写取消时间 | `Order.cancel(operatorId, now)` | `orders.status`、`orders.cancelled_at`（只写一次） | S3 |
| 回补库存一次 | `Bouquet.release(quantity)` | `bouquet.stock_qty >= 0`；`stock_change UNIQUE(order_id, change_type)` 保证同一订单至多一条“取消回补”；成功后 `bouquet.version` 递增 | S3、S4 |
| 写取消回补流水 | `StockChange.record(...)` | `stock_change.after_qty = before_qty + quantity_delta`、`after_qty >= 0` | S3 |
| 写状态日志 | `OrderStatusLog.record(...)` | `order_status_log` 只追加；`from_status ≠ to_status` | S3、S4 |
| 回补失败整体回滚 | 事务边界（`OrderService.cancelOrder`） | 状态更新、回补、流水、日志同事务；MySQL 无跨表 CHECK，一致性由事务保证 | S4 |

## 7 与走查 S3/S4/S5 的对应

| 场景 | 本图落点 | 预期状态与库存变化 |
|---|---|---|
| **S3 正常取消成功** | T2（有效 → 已取消） | 订单 `有效 → 已取消`、写 `cancelledAt`；`stock_qty + N`；新增 1 条“取消回补”流水与 1 条“有效 → 已取消”日志 |
| **S4 重复取消、并发、回补失败与截止边界** | R4 同键重放，R5 新键/并发，R6 失败回滚，R2 截止，故障解除后重试走 T2 | 同键返回首次结果，重复请求无写入。回补失败保持有效，故障解除后可重试成功。恰在截止时刻拒绝 |
| **S5 越权取消他人订单** | R1（E3）；同键未匹配目标订单或顾客时见 R3（E3） | 请求无写入，响应不含原顾客信息或首次结果 |

S1/S2/S6 由活动图与顺序图覆盖：S1、S2 见 [`../activity/place-order-activity.md`](../activity/place-order-activity.md)；S6（取消后再次下单）由 T2 与 T1 串联表达——先按 T2 回补，再按 T1 以新订单号与新幂等键重新扣减。

## 8 与相邻图的一致性

- **类图**：迁移和动作使用 `class-model.md` §4.1—§4.3 的已有操作。取消键命中后的归属核验补足了类图 v0.1 的 A2 表述，待组内确认并同步。
- **顺序图**：取消流程的消息编号沿用 `place-order.md` 的同一套 E/A 编号（E3、E4、E6、A2）；顺序图未覆盖取消流程，本图为其补充说明。
- **协作图**：对象与操作名一致，未引入新对象。
- **数据库**：状态取值、`cancelled_at` 只写一次、取消键在同一顾客范围内唯一（见 [迁移 v2](../database/migration_v2.sql) 的 `uk_orders_customer_cancel_key`）、`stock_change` 的组合唯一与行内 CHECK，均与 `database/schema/order.md` v0.5、`order-status.md` v0.3 对应。

## 9 待确认与已知简化

| 项 | 当前处理 | 若变更的影响 |
|---|---|---|
| 可取消时限 | 写成守卫 `isCancellable(now)`，口径“送达日期 0:00 前”，不写死实现（§4.8） | 改口径需同步本图 T2/R2 与走查 S3/S4 |
| “已完成”占位 | 不画进入它的迁移，只在状态集合中标注 | 若引入完成流转，补 I2/I4 为合法迁移并加走查 |
| 并发取消（E5） | R5 识别条件更新未命中，同键且匹配已提交结果时衔接 R4 | 检查 A2 文案、类图和走查是否一致 |
| 商家拒单 | 不在范围（Q-05 已约定仅顾客本人可取消） | 若放开，需新增守卫与迁移 |

## 变更记录

| 版本 | 日期 | 内容 | 修改人 |
|---|---|---|---|
| v0.1 | 2026-12-01 | 初稿涵盖合法迁移、拒绝和重放路径、非法迁移与数据库规则。区分 R3 键绑定冲突与 R4 合法重放，补齐 S3/S4/S5 引用 | 林伟翔 |
| v0.1 说明修订 | 2026-12-14 | 按 [#18 复核提醒](https://github.com/Longqc666/243-25-project/issues/18#issuecomment-7671978955) 和 `main@dbb29d3` 的运行库约束统一 `orders.customerId` 及取消键联合唯一约束。图源、PNG 与迁移编号不变。 | 林伟翔 |
