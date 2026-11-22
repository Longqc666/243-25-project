# 2026年11月22日互评修订回应

起草：庞延新（victory0703）。基线：main@dfa1b211ba171acc8745ac891e0cee6d8faeb12c。
状态：本地改稿已整理，待本人上传后由相邻负责人和组长复核。本记录不是复核通过证明。

## 来源

- 第21组练悦于2026年11月22日在[Issue #14正式互评](https://github.com/Longqc666/243-25-project/issues/14#issuecomment-7078818624)提出的意见。其评审与本轮检查均为静态文档核对，未执行SQL或程序测试。
- 林伟翔的[11月18日花束域复核](bouquet-domain-by-cancel-2026-11-18.md)，含F-01及F-02。
- main@dfa1b211文末S3接管记录，以及用户/订单/流水当前字典和README D-01—D-06。

## 逐项处理

| 编号 | 意见与处理 | 对应文件 | 本轮状态 |
|---|---|---|---|
| R-01 | UNIQUE(order_id)只保证至多一明细。补订单、唯一明细、库存及适用日志同事务创建，提交前核对明细数为1及合计相等，失败全回滚。业务1:1与数据库约束能力分开说明。 | schema/order.md、er/domain-order.md、er/er-overall.md、schema/relations.md、walkthrough.md S1 | 改稿待复核；未建库查询孤立订单 |
| R-02 | 本域改引订单v0.3/本轮共享v0.4和流水v0.3；不再沿用旧复合唯一键。同步order_item候选键、FD与幂等字段。 | schema/bouquet.md、schema/relations-bouquet.md、design-notes.md | 改稿待复核 |
| R-03 | S1条件扣减增加WHERE version=读取版本，0行整笔回滚并重新读取反馈；不拿旧报价继续写单。S4/S6补旧版本失败后重新读取和确认的前提，避免误称两个旧版本请求首轮都成功。 | walkthrough.md S1/S4/S6、schema/bouquet.md | 示例已静态核对；未运行并发测试 |
| R-04 | 返回幂等首单前先核对登录身份、订单归属及原花束、数量、日期、履约方式。键复用或越权拒绝且不写入；匹配的已成功请求不因当前价/库存/version改变被否定。同键并发冲突恢复也执行这些检查。 | walkthrough.md S2/S7、schema/order.md、er/domain-order.md | 改稿待何奕佳复核 |
| R-05 | S3按林伟翔在dfa1b211的真实确认同步，保留初稿来源及历史署名；新修订不伪写同学已同意。 | walkthrough.md、README.md | 接管事实已有证据；本轮文字同步待复核 |
| F-01 | 采用version BIGINT UNSIGNED并同步DDL及子图。D-01只要求主外键，version为另外采纳的非负计数建议；事务回滚恢复旧值，不写负版本。 | schema/bouquet.md、er/domain-bouquet.md、schema/relations-bouquet.md、两类子图 | 已改稿，待林伟翔复核 |
| F-02 | 采纳真实回应：发布初始化0→N，即使N=0也记一次；设为原余量不写库存事件，其他资料有真实变更时仍递增version。 | schema/bouquet.md、er/domain-bouquet.md、design-notes.md、子图说明 | 方案已有林伟翔回复，本域本轮同步待复核 |
| D-06 | 明确停用商家时同事务下架在架花束，维护状态版本，保留历史及合法取消；检索仍读花束状态。 | schema/bouquet.md、er/domain-bouquet.md | 依据已有统稿决定同步 |

## 原接口意见落实索引

11月17日接口核对表保留历史状态。订单v0.3已实际修改I-03/04/10；流水v0.3已实际修改I-01/02/04/05/06/11；用户v0.2及D-06已有相关回应。以上同学工作不记作本人实现。商家调整独立防重策略、最早日期算法、价格业务上限等仍按负责人待定记录保留，不擅自宣布定稿。

## 验证范围及后续

本轮完成文档、字段/DDL/子图的静态一致性核对，并整理个人完整报告。未执行建表、SQL场景、应用测试或压测；报告中的给定数据为虚构设计推演。提交SHA及新提交URL应在本人实际上传后填入Issue评论，不能提前编造。

本轮共享修改保留原负责人：订单何奕佳、总体ER庞华杰、完整表关系图林伟翔；由本人补说明后请相应负责人复核。旧#9/#10/#12已关闭是上一轮事实，不代表本轮新意见已自动通过。第21组的正式反馈不改写，回应另列。
