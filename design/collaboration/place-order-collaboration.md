# UC-03 预订下单协作图与消息对应 v0.1

> 第25组 · 实验三 · 角色 C（庞延新，victory0703）｜2026-11-30
> 任务 [#18](https://github.com/Longqc666/243-25-project/issues/18)；检查人为何奕佳（B，待检查）。输入为 main@`80f6fbd6538ab0bca42447a15d5a8d38ec666f8e` 的顺序图 v0.1，说明与图源均已读取。[顺序图基线](https://github.com/Longqc666/243-25-project/blob/80f6fbd6538ab0bca42447a15d5a8d38ec666f8e/design/sequence/place-order.md)。以下均为设计推演，未运行程序。

![UC-03 预订下单协作图](place-order-collaboration-v0.1.png)

## 1 转换方法与对象对应

依据顺序图 `.drawio` 中 7 条生命线、M1—M14 的起终点、调用与返回线型，以及[顺序图消息表](../sequence/place-order.md)，手工确定对象布局、连线与分支，再由 AI 辅助生成 draw.io XML 与同一几何布局的 PNG。保留原消息号、发送方向、目标和返回线型；图内较长参数对照第 2 节，不重新编号。顾客为参与者，`User` 仍是类图里的实体，但顺序图未将其作为独立消息对象。M2、M3、M11 为自身消息。`«create»` 表示构造，参数校验和幂等查询为 OrderService 内部行为。

| 协作图对象 | 类/角色 | 关联消息 | 顺序图对象 |
|---|---|---|---|
| 顾客 | 外部参与者 | 发出 M1，接收 M4、M7、M14 | 顾客 |
| :OrderService | OrderService | M1～M10（除不存在的分支不执行）、M12～M14；M2/M3 为自身调用 | OrderService |
| :Bouquet | Bouquet | 接收 M5，返回 M6 或 M8 | Bouquet |
| :Order | Order | 接收 M9 构造 | Order |
| :OrderItem | OrderItem | 接收 M10 构造，M11 自身计算 | OrderItem |
| :StockChange | StockChange | 接收 M12 | StockChange |
| :OrderStatusLog | OrderStatusLog | 接收 M13 | OrderStatusLog |

## 2 消息对应表

以下逐行保留 B 的原始消息表（M1—M14），发送者、接收者、操作、参数、返回及编号可与两个图逐一核对。已发现的源模型简化和约束冲突记录在第 4 节，待作者统一修订。

| 编号 | 发送者 → 接收者 | 操作 | 参数 | 返回 | 需求/异常 |
|---|---|---|---|---|---|
| M1 | 顾客 → `OrderService` | `placeOrder(...)` | customerId、bouquetId、quantity、deliveryDate、fulfillmentType、idempotencyKey | 订单（订单号、状态、金额） | FR-05 |
| M2 | `OrderService` → 自身 | 参数校验 | 数量 1—99、日期在可订窗口、履约方式合法 | 通过 / 拒绝 | E1、Q-02、Q-03 |
| M3 | `OrderService` → 自身 | 按幂等键查已有订单 | idempotencyKey | 已有订单 / 空 | A1、NFR-02 |
| M4 | `OrderService` → 顾客 | 返回首次订单 | orderNo、status、totalAmount | — | A1 |
| M5 | `OrderService` → `Bouquet` | `reserve(qty)` | quantity | 成功 / 失败 | FR-05、B-05 |
| M6 | `Bouquet` → `OrderService` | 失败返回 | 原因：库存不足 / 条件未命中 | — | E2、E5 |
| M7 | `OrderService` → 顾客 | 拒绝下单 | 提示文本 | — | E2、E5 |
| M8 | `Bouquet` → `OrderService` | 成功返回 | afterQty（扣减后剩余量） | — | B-05 |
| M9 | `OrderService` → `Order` | `«create»` 新订单 | customerId、orderNo、totalAmount、deliveryDate、fulfillmentType | `Order` 实例（状态：有效） | FR-05 |
| M10 | `OrderService` → `OrderItem` | `«create»` 新建明细 | bouquetId、quantity、unitPrice（快照） | `OrderItem` 实例 | FR-05、B-08 |
| M11 | `OrderItem` → 自身 | `calculateAmount()` | — | amount = quantity × unitPrice | B-08 |
| M12 | `OrderService` → `StockChange` | `record(...)` | changeType=下单扣减、quantityDelta=-qty、beforeQty、afterQty、orderId | 流水记录 | B-05、G3 |
| M13 | `OrderService` → `OrderStatusLog` | `record(...)` | orderId、fromStatus=null、toStatus=有效、operatorId | 状态日志 | B-06、G3 |
| M14 | `OrderService` → 顾客 | 返回订单号 | orderNo | — | FR-05 |

## 3 场景与事务

- 正常：M1 → M2 通过 → M3 未命中 → M5 成功 → M8 → M9 → M10 → M11 → M12 → M13 → M14。条件扣减、订单及唯一明细、两类日志在同一事务。事务提交成功后向顾客返回。参见 S1、S6。
- A1：M1 → M2 → M3 命中 → M4。复用合法首单，不执行 M5—M13，不重复扣减、不新增日志。具体身份和匹配原请求的规则见 C01。
- E2/E5：M1 → M2 → M3 未命中 → M5 失败 → M6 → M7。没有新增持久化订单/明细或日志；失败请求自身不产生库存变更。参见 S2。
- E1：源 M2 标明参数校验失败，但未给独立返回箭头；暂以注释体现失败，等待 B 更新。E6 回滚由顺序图说明表达，当前图不另造消息编号。取消流程由 UC-04、类操作和 D 状态图支撑，本协作图选择 UC-03 场景，与 B 相同。

## 4 跨图与数据核对

已自动核对原 `.drawio` 中 M1—M14 的发送和接收者，以及 M4、M6、M7、M8、M14 的返回线型。PNG 已生成供阅读；以下为发现的问题与建议，尚待作者修订与组内确认。

| 编号 | 位置 | 发现 | 处理建议（待确认） | 影响 |
|---|---|---|---|---|
| C01 | 顺序图 M2、M3、M4；订单字典 v0.5 | M2 先进行业务参数/日期校验，可能使已经成功的合法重试失去首单返回。M3 命中后返回前缺少归属及原请求参数匹配说明。 | 请 A/B/D 对齐：先认证、解析请求并核验键归属及原请求；匹配首单直接返回、无任何写入；仅新请求再校验当前日期、花束状态及余量。取消 A2 同理，校验当前顾客和目标订单；不泄露他人记录。 | S2、S4、S5 |
| C02 | 顺序图 M5/M8/M10；花束字典 v0.3 第 3.1、5 节 | 类图有 isAvailable()，原顺序图未单列；库存扣减与价格快照的一致版本及归还库存的版本变化未画出。 | 请 B 在操作说明/图中明确先读取当前状态、同版本报价和余量，再进行含上架、余量、version 的条件扣减；成功递增 version，冲突回滚。D 核对活动路径。 | S1、S2、S6 |
| C03 | 顺序图 M2、M6–M8、M12/M13；类图 4.1/4.2 | E1 没有独立返回箭头，创建/日志失败 E6 只有说明；并发败方“不改变库存”容易误读为全局值未变。 | B/D 完善失败与回滚出口；失败请求自身没有持久化写入，其他成功事务的库存变化保留。状态图 E6 的失败路径必须返回原状态。 | S2、S4 |
| C04 | 顺序图 M9–M14；订单/流水字典 | M9 需要 totalAmount，M11 稍后计算；M12 参数未列花束与操作人，M14 只标订单号而服务契约返回 Order。 | A/B 统一计算与持久化先后：提交前订单合计等于唯一明细 amount；明确同版本单价、订单/花束/操作人及变更前后数量；M14 的返回字段与操作契约对齐。 | S1、S6 |

详见 [六场景走查](../walkthrough.md)。图和说明需随 B 的顺序图更新同步。未得到 B 的实际复核回复，Issue #18 的检查项保持待复核。修订提交 SHA 在真实上传后补记。

## 5 版本与工具记录

| 版本 | 日期 | 内容 | 当前状态 |
|---|---|---|---|
| v0.1 | 2026-11-30 | 以 `80f6fbd` 顺序图为基线生成协作图、对象及消息对应、三条路径和源模型问题清单 | 初稿；待本人核对及 B 检查，实际提交 SHA 待回填 |

工具：draw.io（可编辑 XML 格式）；ChatGPT 辅助分析、生成 XML/PNG、走查文字。AI 产出已按源图程序化比对消息编号、端点、返回线型，图稿按实际生成文件检查。本人采纳、手工修改与答辩核验按实际发生情况登记；当前没有应用程序运行或组员评审完成证据。
