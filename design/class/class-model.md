# 类图与关键操作说明（实验三 · A）

> 鲜花预订与交易平台 · 第 25 组 · 组长：庞华杰
> 版本：v0.2（2026-12-11）　主责：庞华杰（A，兼组长）　交叉检查：林伟翔（D）
> 依据：[`design/README.md`](../README.md) v1.0、[需求简表](../../requirements/requirements.md)、[UC-03](../../requirements/uc-03-place-order.md)、[UC-04](../../requirements/uc-04-cancel-order.md)、[订单表](../../database/schema/order.md)、[花束表](../../database/schema/bouquet.md)、[状态与流水表](../../database/schema/order-status.md)
> 图源：`class-model-v0.1.drawio` ｜ 导出：`class-model-v0.1.png`（本次仅修订文字口径，未改类/关系，图源继续有效）
> 检查状态：D 林伟翔已于 2026-12-04 在 [Issue #16](https://github.com/Longqc666/243-25-project/issues/16) 完成检查，本文已按其第 2 点修订 A1/A2 与 `reserve` 契约；检查记录见 §7。

## 1 设计范围与类图

### 1.1 范围

本轮只围绕 **UC-03 预订下单** 与 **UC-04 取消订单** 的同一业务闭环建模。类图要能支撑：

- 顾客提交预订：校验花束、数量、送达日期与履约方式，扣减可预订数量，生成订单与明细，记录库存流水和状态日志；
- 顾客取消本人有效订单：校验归属、状态与可取消时限，置为已取消，回补一次库存，保留历史；
- 重复提交、重复取消、库存不足、并发争用、越权取消等异常或备选路径。

不在本轮类图中展开：支付、退款、物流、评价、登录实现、商家拒单、订单完成流转。界面类、控制器和仓储类也不单独建模；持久化由 `OrderService` 所在的应用层完成，属于实现细节。

### 1.2 类图

![订单—取消核心类图 v0.1](class-model-v0.1.png)

读图约定：

- 深蓝色 `OrderService` 是应用服务，不放业务状态；红色是订单实体，绿色是花束实体，蓝色是用户实体，橙色是只追加的记录类。
- 实线表示关联；`Order` 与 `OrderItem` 之间的实心菱形表示组合，订单明细不能脱离订单存在；虚线表示依赖或说明连接。
- `CancelResult` 是 `cancelOrder` 的返回结果（订单号、状态、取消时间），不是持久化实体，因此不单列类框。
- 数量单位为束，金额单位为元；金额与数量精度按数据库字典。

## 2 类清单

| 类 | 类型 | 职责 | 对应需求 / 用例 | 数据库落点 |
|---|---|---|---|---|
| `User` | 实体 | 身份、角色与数据归属 | FR-08；UC-03/UC-04 的登录与归属校验 | `user`（只引用，不在本轮展开字段） |
| `Bouquet` | 实体 | 花束资料、上下架状态与当前可预订数量 | FR-05、FR-07；UC-03/UC-04 | `bouquet` |
| `Order` | 实体 | 订单生命周期、归属、金额与取消时间 | FR-05、FR-07；UC-03/UC-04 | `orders` |
| `OrderItem` | 实体 | 订单明细、数量、成交单价快照与行金额 | FR-05；UC-03 | `order_item` |
| `StockChange` | 记录 | 库存扣减/回补的只追加流水 | NFR-01、NFR-02；UC-03/UC-04 | `stock_change` |
| `OrderStatusLog` | 记录 | 订单状态每次流转的只追加日志 | FR-07；NFR-02；UC-04 | `order_status_log` |
| `OrderService` | 服务 | 下单/取消的用例编排、事务边界与幂等 | FR-05、FR-07；NFR-01～NFR-03 | 无独立表；跨表事务在应用层 |

### 2.1 关键属性说明

- `Order.status`：本期只流转 `有效 → 已取消`；“已完成”仅作为数据库/展示占位，不设计进入它的迁移。
- `Order.idempotencyKey` / `cancelIdempotencyKey`：分别保存下单、取消请求键；数据库唯一约束负责兜底重复请求。
- `Bouquet.stockQty`：当前可预订数量，不得为负；下单条件扣减，取消按原订单数量回补，不要求花束仍上架。
- `OrderItem.unitPrice`：下单时的成交单价快照；商家后续改价不影响历史明细。
- `StockChange.beforeQty` / `afterQty`：本次变更前后的实际剩余量；与 `bouquet.stockQty` 在同一事务内保持一致。
- `OrderStatusLog.fromStatus` / `toStatus`：一次流转一行，只追加、不更新、不删除。
- `OrderService`：不保存业务状态，只负责校验顺序、幂等判重、调用实体操作和提交事务。

## 3 关系与多重性

| 关系 | 多重性 | 语义 | 实现 / 约束 |
|---|---|---|---|
| `User` — `Order` | 1 : 0..* | 一个顾客可以有多笔订单；每笔订单只属于一个顾客 | `orders.user_id → user.id`；归属判断在应用层，外键不代替越权校验 |
| `User` — `Bouquet` | 1 : 0..* | 一个商家可以发布多种花束；每种花束只有一个发布商家 | `bouquet.seller_id → user.id` |
| `Order` ◆— `OrderItem` | 1 : 1 | 本期一单一花束；明细不能脱离订单存在 | `order_item.order_id → orders.id`；`UNIQUE(order_id)` 保证至多一条；创建事务保证至少一条 |
| `Bouquet` — `OrderItem` | 1 : 0..* | 一种花束可以出现在多条历史明细中；一条明细只引用一种花束 | `order_item.bouquet_id → bouquet.id`；历史明细不因下架或改价改变 |
| `Bouquet` — `StockChange` | 1 : 0..* | 一种花束有多条库存变化流水 | `stock_change.bouquet_id → bouquet.id`；每次变化一行 |
| `Order` — `StockChange` | 1 : 0..* | 一笔订单可有关联的扣减/回补流水；商家调整流水可不关联订单 | `stock_change.order_id` 可空；`UNIQUE(order_id, change_type)` 保证同一订单同类型最多一条 |
| `Order` — `OrderStatusLog` | 1 : 0..* | 一笔订单有多条状态流转日志 | `order_status_log.order_id → orders.id`；只追加 |

组合与普通关联的区别：`OrderItem` 是订单的组成部分，订单不存在时明细没有独立意义；`Bouquet` 与 `OrderItem` 是普通关联，花束下架或改价后历史明细仍保留。

## 4 关键操作说明

### 4.1 `OrderService.placeOrder`

**签名**

```text
placeOrder(customerId: Long, bouquetId: Long, quantity: int,
           deliveryDate: Date, fulfillmentType: FulfillmentType,
           idempotencyKey: String): Order
```

**输入**

| 参数 | 类型 | 约束 |
|---|---|---|
| `customerId` | Long | 当前登录顾客；角色必须是顾客 |
| `bouquetId` | Long | 必须存在；花束当前已上架 |
| `quantity` | int | 1～99 束；不超过当前可预订数量 |
| `deliveryDate` | Date | 非空；具体可选窗口按 UC-03 / Q-03 的统一口径，不在本类写死算法 |
| `fulfillmentType` | FulfillmentType | 自提 / 配送 |
| `idempotencyKey` | String | 非空；同一请求重试复用同一键 |

**输出**：新建的 `Order`，包含订单号、状态“有效”、金额合计、下单时间；订单明细与流水已随事务落库。订单号生成规则按数据库待确认项，本类只保留输出，不写具体算法。

**前置条件**：顾客已登录且角色为顾客；请求参数完整；`idempotencyKey` 已由调用方生成。

**主流程**

1. 接收请求，校验登录状态与角色；不通过走 E1。
2. 校验数量、送达日期、履约方式等参数；不通过走 E1。
3. 按 `idempotencyKey` 查订单：命中后先核验归属（`customerId`）与原请求参数（花束、数量、送达日期、履约方式）；一致则返回首次订单，**不再校验库存、不再扣减**，走 A1；不一致只提示“请求键已被使用/无权”，**不返回首单信息**，走 A1′（对应顺序图 M4′）。未命中继续。
4. 读取花束，调用 `Bouquet.isAvailable()`；下架或剩余量为 0 走 E2。
5. 调用 `Bouquet.reserve(quantity, expectedVersion)` 条件扣减（`expectedVersion` 取第 4 步读取的 `bouquet.version`）；扣减未命中走 E2/E5。
6. 创建 `Order` 与 `OrderItem`，写入单价快照与行金额；订单合计等于本期唯一明细金额。
7. 调用 `StockChange.record(...)` 写“下单扣减”流水，调用 `OrderStatusLog.record(...)` 写创建/有效日志。
8. 提交事务，返回订单。

**失败与备选**

| 编号 | 触发 | 处理 | 数据结果 |
|---|---|---|---|
| E1 | 未登录、角色不符、数量/日期/履约方式非法 | 拒绝并返回可定位提示 | 不生成订单，不改变库存 |
| E2 | 花束下架、剩余量为 0 或不足 | 拒绝并提示库存不足/不可预订 | 不生成订单，不改变库存 |
| E5 | 条件扣减未命中（并发争用） | 返回失败或按约定重试；不得写负库存 | 不生成订单，库存保持原值 |
| A1 | 同一 `idempotencyKey` 重复到达，且归属与原请求参数一致 | 核验后返回首次订单，不再校验库存 | 订单数与库存变化次数均为 1 |
| A1′ | 键已存在但归属或原请求参数不一致（顺序图 M4′） | 拒绝并提示“请求键已被使用/无权”，不返回首单信息 | 无任何新增或改写；不泄露首单内容 |

**事务边界**：`reserve`、订单与明细写入、`StockChange` 与 `OrderStatusLog` 写入必须在同一事务提交；任一步失败整体回滚。幂等判重必须先于库存校验，否则首单把最后一束订走后，同一请求重试会被误判为“售罄”。

**对应需求**：FR-05、NFR-01、NFR-02、NFR-03；走查 S1、S2。

### 4.2 `OrderService.cancelOrder`

**签名**

```text
cancelOrder(customerId: Long, orderNo: String,
            cancelIdempotencyKey: String, now: DateTime): CancelResult
```

**输入**

| 参数 | 类型 | 约束 |
|---|---|---|
| `customerId` | Long | 当前登录顾客；角色必须是顾客 |
| `orderNo` | String | 非空；订单必须存在 |
| `cancelIdempotencyKey` | String | 非空；同一取消请求重试复用同一键 |
| `now` | DateTime | 用于判断“送达日期 0:00 前”的暂定可取消时限 |

**输出**：`CancelResult`，含订单号、状态“已取消”、取消时间；库存已回补一次，状态日志已追加。

**前置条件**：顾客已登录且角色为顾客；订单号与取消键已由调用方生成。

**主流程**

1. 接收请求，校验登录状态与角色；不通过走 E3 的未登录/角色分支。
2. 按 `cancelIdempotencyKey` 查取消结果：命中后先核验当前顾客、目标订单与取消键的绑定关系；一致则返回首次取消结果，**不再校验状态**，走 A2；不一致按 E3 统一提示，**不返回首次结果**。未命中继续。
3. 读取订单，调用 `Order.isOwnedBy(customerId)`；订单不存在或非本人走 E3。
4. 调用 `Order.isCancellable(now)`：状态必须为“有效”，且未超过“送达日期 0:00 前”；不通过走 E4。
5. 调用 `Order.cancel(customerId, now)`，以“状态 = 有效”为条件置为“已取消”并写 `cancelledAt`；条件更新未命中走 E4/E5。
6. 调用 `Bouquet.release(orderItem.quantity)` 回补库存；同一订单只允许回补一次，失败走 E6。
7. 调用 `StockChange.record(...)` 写“取消回补”流水，调用 `OrderStatusLog.record(...)` 写“有效 → 已取消”日志。
8. 提交事务，返回 `CancelResult`。

**失败与备选**

| 编号 | 触发 | 处理 | 数据结果 |
|---|---|---|---|
| E3 | 订单不存在、非本人、未登录/角色不符、取消键与当前顾客或目标订单不匹配 | 统一提示“订单不存在或无权操作”；越权响应不含原顾客信息 | 订单与库存均不变 |
| E4 | 已取消、已完成占位、超过可取消时限 | 拒绝并说明当前不可取消；不同键的重复取消提示“订单已取消” | 订单与库存均不变 |
| E5 | 条件更新未命中（并发取消） | 同键按幂等返回首次结果；不同键提示“订单已取消” | 只回补一次，只写一条状态日志 |
| E6 | 回补或日志写入失败 | 整体回滚 | 订单仍为有效，库存不增加，不出现“已取消但未回补” |
| A2 | 同一 `cancelIdempotencyKey` 重复到达，且当前顾客与目标订单匹配 | 核验后返回首次取消结果，不再校验状态 | 库存不重复回补，日志不重复追加 |

**事务边界**：状态条件更新、库存回补、`StockChange` 与 `OrderStatusLog` 写入在同一事务；回补失败整体回滚。同键重复取消必须先于归属与状态校验判重，避免首次取消成功后重试被改判为“订单已取消”。

**对应需求**：FR-07、NFR-02、NFR-03；走查 S3、S4、S5。

### 4.3 实体与记录类操作

| 操作 | 输入 → 输出 | 规则与失败 |
|---|---|---|
| `Bouquet.isAvailable()` | 无 → boolean | `status = 已上架` 且 `stockQty > 0` 才为真；只读，不改变状态 |
| `Bouquet.reserve(qty, expectedVersion)` | `qty: int`、`expectedVersion: long` → 扣减后剩余量/成功标志 | 以“已上架、`stockQty >= qty`、`version = expectedVersion`”为条件扣减，成功后版本 +1；不足走 E2，条件未命中走 E5；必须在订单事务内 |
| `Bouquet.release(qty)` | `qty: int` → 回补后剩余量 | 按原订单数量回补；同一订单只回补一次；不自动上架；失败走 E6 |
| `Order.isOwnedBy(userId)` | `userId: Long` → boolean | 只读判断订单归属，不做状态校验 |
| `Order.isCancellable(now)` | `now: DateTime` → boolean | 状态为“有效”且未超过可取消时限；只读 |
| `Order.cancel(operatorId, now)` | `operatorId: Long`、`now: DateTime` → void | 守卫通过后置“已取消”并写 `cancelledAt`；不负责库存回补，由服务编排 |
| `StockChange.record(...)` | 订单/花束、变化量、变更类型 → void | 只追加；`afterQty = beforeQty + quantityDelta`；`afterQty >= 0`；同一订单同类型只允许一条 |
| `OrderStatusLog.record(...)` | 订单、前后状态、操作人 → void | 只追加；`fromStatus ≠ toStatus`；取消写“有效 → 已取消” |

## 5 状态、约束与数据库映射

| 业务规则 | 类 / 操作 | 数据库落点 | 走查 |
|---|---|---|---|
| 重复下单只产生一笔业务效果 | `OrderService.placeOrder` + `idempotencyKey` | `orders.idempotency_key UNIQUE` | S2 |
| 重复取消只回补一次 | `OrderService.cancelOrder` + `cancelIdempotencyKey` + 状态条件更新 | `orders.cancel_idempotency_key UNIQUE`；`stock_change UNIQUE(order_id, change_type)` | S4 |
| 可预订数量不得为负 | `Bouquet.reserve` | `bouquet.stock_qty >= 0`；`stock_change.after_qty >= 0` | S1、S2 |
| 取消按原数量回补、不要求仍上架 | `Bouquet.release` | `stock_change.quantity_delta` 为正；`bouquet.stock_qty` 增加 | S3、S6 |
| 仅本人可取消 | `Order.isOwnedBy` / `cancelOrder` | `orders.customerId`；应用层按登录态过滤 | S5 |
| 状态与时限合法 | `Order.isCancellable` / `Order.cancel` | `orders.status` CHECK；`cancelled_at` | S3、S4 |
| 历史保留、只追加 | `OrderStatusLog.record`、`StockChange.record` | `order_status_log`、`stock_change` 只插入 | S3、S4 |
| 成交单价快照 | `OrderItem.unitPrice` | `order_item.unit_price` 写入后不更新 | S1 |
| 一单一花束 | `Order` 1—1 `OrderItem` | `UNIQUE(order_id)` | S1、S6 |

## 6 与其他图的一致性约定

- **顺序图**：所有对象必须是本类图中的类；所有消息名必须是本文件的操作名；参数与返回值按第 4 节。B 何奕佳可以调整消息编号，但不能改操作名；新增对象先与 A 对齐类图。`OrderService` 的自身消息（M2 基本校验、M3 查订单并核验重放、M5 业务校验）视为 `placeOrder` 的内部步骤，不新增实体类操作。
- **协作图**：对象、连接、消息方向与顺序图一致；对象—消息对应表引用本文件的操作名。
- **状态图**：`Order` 只有 `有效`、`已取消` 两个可流转状态；“已完成”仅占位。守卫对应 `isOwnedBy`、`isCancellable`，动作对应 `Order.cancel`、`Bouquet.release`、`OrderStatusLog.record`。
- **活动图**：下单主流程的校验、库存判断、扣减、创建订单、写流水分别对应 `placeOrder`、`isAvailable`、`reserve`、`OrderItem`、`StockChange.record`；异常出口对应 E1、E2、E5、A1。
- **走查**：S1～S6 的“模型依据”列必须能指到本文件的具体操作和上述数据库约束；不得只写“按设计”。
- **变更控制**：类名、操作名、状态名或异常编号变化时，同一提交内更新本文件、PNG、`.drawio`，并在 Issue #16 说明影响；不静默改名。

## 7 检查记录

| 检查项 | 检查人 | 结论 | 证据 |
|---|---|---|---|
| 类职责与操作是否支撑下单、取消及异常路径 | 林伟翔（D） | 通过；含 A1/A2 重试核验的整改要求，已按顺序图 M3/M4/M4′ 与状态图 R1/R3 修订 §4.1/§4.2 | [D 的检查（#16）](https://github.com/Longqc666/243-25-project/issues/16#issuecomment-7314147610) |
| 顺序图消息是否都能落到本类图操作 | 庞华杰（A） | 通过；M1–M15 与 `placeOrder`/`reserve`/`record`/`calculateAmount` 一致，M2/M3/M5 为内部步骤，M6 的 `expectedVersion` 已补进 §4.3 | [A 的检查（#17）](https://github.com/Longqc666/243-25-project/issues/17) |
| 类图与状态图/活动图的接口是否一致 | 林伟翔（D）建模时核对；庞延新（C）在 #19 复核 | 通过；状态图 T1/T2、R1–R6 对应 `isOwnedBy`/`isCancellable`/`cancel`，活动图 v0.2 的 N4/N5/N11 对应 `isAvailable`/`reserve`/返回订单号 | #16、#19 |
| 图源、PNG 与说明是否同版本 | 庞华杰（A） | 已自检；本次仅改说明文字与契约，未改类/关系，v0.1 图源与 PNG 继续有效 | 本文件、`class-model-v0.1.drawio`、`class-model-v0.1.png` |

> 本类图未运行程序，所有规则均为设计模型；后续走查只写“设计推演”，不写成“测试通过”。

## 8 版本记录

| 版本 | 日期 | 变更 | 作者 |
|---|---|---|---|
| v0.1 | 2026-11-30 | 初稿：7 个类、7 组关系、`placeOrder`/`cancelOrder` 及实体操作说明；与设计基线 v0.1 对齐 | 庞华杰 |
| v0.2 | 2026-12-11 | 按 D 的 #16 检查意见修订：A1/A2 重放先核验归属与原请求（对齐 M3/M4/M4′、R1/R3），`Bouquet.reserve` 补 `expectedVersion`，`orders.user_id` 更正为 `customerId`，§7 回填检查记录；设计基线同步到 v1.0 | 庞华杰 |

## 9 参考

- [实验三分工与建模约定](../README.md)
- [需求简表 FR-05、FR-07、NFR-01～03](../../requirements/requirements.md)
- [UC-03 预订下单](../../requirements/uc-03-place-order.md)、[UC-04 取消订单](../../requirements/uc-04-cancel-order.md)
- [订单表](../../database/schema/order.md)、[花束表](../../database/schema/bouquet.md)、[状态与流水表](../../database/schema/order-status.md)
- 课程材料《01_软件设计实验指导书 v1.7》第二、四、五节
