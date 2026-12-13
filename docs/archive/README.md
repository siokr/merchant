# 归档：历史设计与过程文档

本目录下的内容**不代表当前实现**，仅作追溯用途。

## 为什么保留

这个项目在 2026-06 期间经过多轮 AI 辅助的需求分析、方案设计与实施，
`superpowers/` 与 `mainmember/` 是那一阶段的产物。它们记录了当时的判断依据与取舍，
在重构时可以回答「当初为什么这么做」。其中：

- `mainmember/ARCHITECTURE.md` — 分层与关键决策的原始说明（已提炼为 [`../architecture.md`](../architecture.md)）
- `mainmember/PROJECT-OVERVIEW.md` — 2026-06-10 的项目全景（已有部分内容过时）
- `mainmember/{spec,design-framework}.md` — 最早的课程作业级设计草稿
- `superpowers/specs` — 每轮优化的设计稿
- `superpowers/plans` — 每轮优化的实施清单（含大量已被推翻的方案）

## 阅读时注意

- 文档里写的「已实现」需要以代码为准，例如价格生成方式在 2026-06-21 已从
  `Math.random()` 改为「时间桶 + 哈希种子」，旧文档中的描述已不准确；
- 文档中提到的 `merchant_sim.sql` 并不存在，当前建库由
  `merchant-backend/src/main/resources/db/migration/` 下的 Flyway 脚本负责；
- 部分 TODO 标记（如 `three_partners`、`five_items` 成就）已经实现，旧清单未更新。

整改完成后，本目录可按需删除——它不影响项目运行。
