# UC-03 预订下单协作图与消息对应 v0.4（待复核）

> 第25组 · 实验三 · 角色 C（庞延新）｜任务 [#18](https://github.com/Longqc666/243-25-project/issues/18)
> 基线：[B 顺序图说明](../sequence/place-order.md)（v0.3 消息基线，v0.4 更新图版）（修订提交 [3601667](https://github.com/Longqc666/243-25-project/commit/3601667bd05a8b91f315ff81e4b641b4daec6ec1)、源文件 [9be6077](https://github.com/Longqc666/243-25-project/commit/9be60775981321852c30af6a782c259219a9e543)、导出图 [e36722c](https://github.com/Longqc666/243-25-project/commit/e36722c2aea2e3cd626da09c09fe4c98cb1e629d)）。
> 本稿为模型静态核对，未运行程序；组员复核意见按实际回执补记，未提前填写。

![UC-03 预订下单协作图 v0.4](place-order-collaboration-v0.4.png)

[可编辑 draw.io 图源](place-order-collaboration-v0.4.drawio)

## 1 对象和消息表示

共包含顾客、`OrderService`、`Bouquet`、`Order`、`OrderItem`、`StockChange`、`OrderStatusLog` 七个对象。顾客是外部参与者，不额外绘制 `User`。M2、M3、M5 为 `OrderService` 自身消息；M12 为 `OrderItem` 自身消息。M4、M4′、M7、M8、M9、M15 为虚线返回，其中 **M4′ 为拒绝返回**，用红色虚线区别于正常返回。v0.4 用人形标示顾客，修正 PNG 中的箭头方向，M10/M11 使用带 «create» 的创建箭头。

v0.3 只对齐 B 顺序图 v0.3 的三处改动，其余消息与 v0.2 相同：

- **M3 扩写**：由“按幂等键查已有订单”改为“查单 **+ 核验归属与原请求参数**”（对应 AC-UC03-09、R-04）。
- **M4 限定**：只有归属与参数一致时才返回首单；不再无条件返回。
- **新增 M4′**：键存在但归属或参数不符 → 拒绝，不返回订单信息、不产生任何写入。与顺序图一致，**不占用新编号**。

## 2 消息对应表

消息按 B 的顺序图 v0.3 对照。M4′ 表示同键核验失败的拒绝分支，沿用 M4 的编号体系。

| 编号 | 发送者 → 接收者 | 操作 | 参数 | 返回 | 对应需求 / 异常 |
|---|---|---|---|---|---|
| M1 | 顾客 → `OrderService` | `placeOrder(...)` | customerId、bouquetId、quantity、deliveryDate、fulfillmentType、idempotencyKey | 正常返回见 M15；合法重放返回见 M4 | FR-05 |
| M2 | `OrderService` → 自身 | 基本校验 | 登录身份、幂等键是否提供 | 通过 / 拒绝 | FR-08 |
| M3 | `OrderService` → 自身 | 按幂等键查订单，并核验归属与原请求参数 | idempotencyKey、当前 customerId、原请求的花束 / 数量 / 日期 / 履约方式 | 首单（归属与参数一致）/ 不匹配 / 空 | A1、NFR-02、NFR-03 |
| M4 | `OrderService` → 顾客 | 返回首次订单（**仅当归属与参数一致**） | orderNo、status、totalAmount | — | A1 |
| M4′ | `OrderService` → 顾客 | 键存在但归属或参数不符：**拒绝** | 提示文本（不返回订单信息） | — | 不新增编号；不泄露他人订单 |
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

## 3 关键路径和事务

- **正常**：M1 → M2 通过 → M3 未命中 → M5 → M6 → M9–M15。M6 与 M10–M14 同事务，提交后才返回。
- **A1（合法重放）**：M1 → M2 → M3 命中且归属、参数一致 → M4；不走 M5–M14，不重复扣库存、不写日志。
- **A1（命中但不符）**：M1 → M2 → M3 命中但归属或参数不一致 → **M4′**；同样不走 M5–M14，不返回他人订单信息、无任何写入。这是 v0.3 相对 v0.2 补上的分支。
- **E2 / E5**：M6 条件扣减失败 → M7 → M8；若活动图 D3 已发现下架或余量不足，可先返回 E2。失败方无持久化写入，其他成功事务的扣减保留。
- **E1 / E6**：E1 的业务参数拒绝对应 M5，不新增返回消息编号；任一步持久化失败整体回滚（E6），不留部分记录。

## 4 评审和待确认项

| 编号 | 当前状态 | 待确认 |
|---|---|---|
| C01 | **A1 与 A2 均已闭合**。A1 由 M3/M4/M4′ 核验归属和原请求；A2 已同步到[类图 §4.2](../class/class-model.md#42-orderservicecancelorder)，命中取消键后核验当前顾客和目标订单，对应状态图 R3/R4 | [A 的终审意见](https://github.com/Longqc666/243-25-project/issues/18#issuecomment-7606523109)。协作图新版仍待 B 最终复核。 |
| C02 | 已同步 M6 的 `expectedVersion`；M9 说明 version+1 | 已核对。[B 的 #18 复核](https://github.com/Longqc666/243-25-project/issues/18#issuecomment-7508200454) 确认扣减校验上架、余量和版本。[D 的活动图 v0.2](https://github.com/Longqc666/243-25-project/commit/a4f2ba21d0b50e8dc936af24f3d33b536f70b827) 的 N4 从同一版本读取上架状态、余量和报价，N5 按该版本扣减。 |
| C03 | 已区分失败方无写入与全局库存；M4′ 补上了“键命中但无权”的拒绝返回 | E1 仍无独立返回编号；E6 只在事务说明中表达，不声称已做程序测试 |
| C04 | 金额顺序已核对；M13 参数表已补花束与操作者 | M15 已统一为仅返回 orderNo（[B 的 #18 复核](https://github.com/Longqc666/243-25-project/issues/18#issuecomment-7508200454)、[D 的活动图 v0.2](https://github.com/Longqc666/243-25-project/commit/a4f2ba21d0b50e8dc936af24f3d33b536f70b827) 的 N11）。[#28](https://github.com/Longqc666/243-25-project/pull/28) 的 `placeOrder` 在写库前算好合计、订单头与唯一明细复用同一金额；M13 参数表已按 N8 补 `flowerId`、`operatorId`。代码侧库存流水 INSERT 仍缺 `change_type`/`before_qty`/`after_qty`/`operator_id`，待 B 补齐（见 [C04 核对记录](../../docs/acceptance/c04-order-write-contract.md)）。 |

详见 [六场景走查](../walkthrough.md)。本节于 2026-12-12 回填 A 的终审意见。协作图新版和 S1/S2 待何奕佳核对。

## 5 版本与工具记录

| 版本 | 日期 | 内容 | 状态 |
|---|---|---|---|
| v0.1 | 2026-11-30 | 以 `80f6fbd` 顺序图为基线生成协作图、对象与消息对应、三条路径和源模型问题清单 | 已被 v0.2 取代 |
| v0.2 | 2026-12-06 | 对齐顺序图 v0.2（新增 M5、旧 M5–M14 顺延为 M6–M15），补 expectedVersion 说明 | 已被 v0.3 取代 |
| v0.3 | 2026-12-10 | 对齐顺序图 v0.3：M3 扩为查单 + 核验归属与参数，M4 限定一致才返回，新增 M4′ 拒绝返回（红色虚线）；结案 C01 的 A1 部分 | 待 B 复核 |

| v0.4 | 2026-12-13 | 统一顾客参与者符号、箭头方向及图源和 PNG。M13 图中文字补花束、操作者，与现有参数表一致。 | 待 B 复核 |

工具：draw.io（可编辑 XML 格式）；图源与 PNG 由同一份几何数据生成（脚本见仓库外本地记录），保证导出图与源文件布局一致。AI 辅助生成 XML、PNG 和说明。核对范围包括消息编号、端点和线型，属于设计核对。
