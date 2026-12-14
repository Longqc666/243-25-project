# 鲜花预订与交易平台软件工程实验

本仓库保存小组需求分析、数据库设计和软件设计的共享成果及真实协作记录。当前实验一包含发布花束、检索与详情、预订下单、取消订单四项核心业务。

组号：25　项目：花店管理系统　组长：庞华杰

仓库链接：[地址](https://github.com/Longqc666/243-25-project)　Projects链接：[地址](https://github.com/users/Longqc666/projects/7)　课程账号访问检查：已填

## 分工

每组3—4人，组长也做实质分析；使用本人账号，任务在Issue中明确，组员交叉检查。下表只维护稳定的分工入口，状态在Projects更新。

| 成员标识与账号 | 主责工作 | Issue入口 |
|---|---|---|
| 庞华杰 | 发布花束、管理我的花束用例 | [#1](https://github.com/Longqc666/243-25-project/issues/1) / [#5](https://github.com/Longqc666/243-25-project/issues/5) |
| 庞延新 | 检索并查看花束用例 | [#2](https://github.com/Longqc666/243-25-project/issues/2) |
| 何奕佳 | 预订下单用例 | [#3](https://github.com/Longqc666/243-25-project/issues/3) |
| 林伟翔 | 取消订单用例 | [#4](https://github.com/Longqc666/243-25-project/issues/4) |

实验三（软件设计）按五类图重新分工，约定与检查闭环见 [design/README.md](design/README.md)；任务入口为 [#16](https://github.com/Longqc666/243-25-project/issues/16)（A 庞华杰）、[#17](https://github.com/Longqc666/243-25-project/issues/17)（B 何奕佳）、[#18](https://github.com/Longqc666/243-25-project/issues/18)（C 庞延新）、[#19](https://github.com/Longqc666/243-25-project/issues/19)（D 林伟翔）。

## 成果入口

- [系统概述与范围](requirements/scope.md)
- [需求简表](requirements/requirements.md)
- [用例对应及个人负责部分](requirements/use-cases.md)
- [数据库设计目录](database/README.md)
- [软件设计目录](design/README.md)
- [协作图与消息对应（C 庞延新，v0.4）](design/collaboration/place-order-collaboration.md)
- [六场景走查（C 庞延新汇总，v0.4）](design/walkthrough.md)
- [大模型使用记录](records/ai-use.md)
- [检索与详情规则落实及日期后续安排（2026-11-07）](records/rules-uc02-uc06-2026-11-07.md)

课堂登记使用材料包中的03_第1次课小组工作表.docx，引用这里的实际成果与Issue检查记录，无需另写第二份登记表。

## 使用步骤

1. 将本ZIP解压到独立小组目录。可以用支持Markdown的编辑器填写；也可用Word等熟悉的工具保存等效成果，并同步更新文件入口。
2. 网页上传时，在自己的私有仓库中保留相同目录结构。若已有本地Git仓库，可按操作说明第9步推送；首课不强制命令行。
3. 维护已有Issue的负责人、完成条件、成果链接和实际检查结论；任务模板可按组内需要使用。
4. 围绕发布、检索、下单、取消建立真实Issue，指定真实账号，写完成条件，并加入Todo／In Progress／Done看板。
5. 邀请课程指定账号加入仓库Collaborators，单独为该账号开通Projects的Read权限；组员看板权限为Write。账号以课堂通知为准，两处均须确认。

## 阶段版本

实验一lab1按第2次课材料v1.4、指导书v1.7登记：先提交脱敏共享需求成果，再在全组“互评与提交记录”末尾填写仓库链接和最终提交页面链接；该链接已包含完整SHA，不再另抄哈希或另做登记表。看板与成果入口在本README，个人Issue或贡献链接写入本人报告。

最终由组长提交一个小组ZIP，仅包含每人的完整Word报告和全组一份互评与提交记录Word。完整用例图、需求表及全部三个详细用例直接放入个人报告；绘图源文件、单独图片、PDF报告和过程截图包不再必交。身份完整的报告经课程渠道提交。实验二、三的阶段登记按各自最新指导书执行。

三项实验为4、4、8课时。占位文字和空表不算完成；个人报告仍按模板完整提交，私有仓库不因检查而改为公开。

## 代码目录与改造分工

现有代码基线已导入 [code/](code/README.md)，按后端 / 前端分层；数据库基线见 [database/schema.sql](database/schema.sql)，初始化说明见 [database/README.md](database/README.md)。

- 代码结构、启动命令、当前缺口：[code/README.md](code/README.md)
- 四人改造分工、共享契约、分支与 PR 规则：[docs/代码改造分工.md](docs/代码改造分工.md)

**注意**：code/ 是现有 CRUD Demo 的基线，不是 FR-01～FR-08 的最终实现。当前仍缺后端登录态、商家归属/上下架、订单明细/库存流水、取消回补和测试；不要直接把它当成已完成功能验收。改造按分工表认领，一人一个模块，作者与检查人分离。
