# ForeignServerTranslator 文档

ForeignServerTranslator(代码内缩写 `fst`,外语服务器翻译)的分类文档。文档以中文为主，功能名保留英文本名，便于与代码和设置界面对照。

## 从哪里开始

| 你是 | 从这里开始 |
| --- | --- |
| 玩家 | [README 的安装与隐私说明](../README.md) |
| 想了解翻译链路怎么组织的人 | [架构总览](architecture.md) |
| 想改 fst 代码 | [开发指南](development.md) 与[架构总览](architecture.md) |
| 准备发版 | [版本与发布](release.md) |
| 改动后需要验证 | [测试指南](testing.md) |
| 遇到不认识的词 | [术语表](glossary.md) |

## 文档地图

```text
docs/
|-- README.md           本页：文档导航
|-- architecture.md     架构总览：入口、UI 挂载、聊天翻译链路、翻译服务、Neon 聚合形态
|-- development.md      开发指南：环境、构建命令、代码与反射纪律
|-- release.md          版本与发布：v* 版本号、deploy 任务链、CI
|-- testing.md          测试指南：按功能的手测清单
`-- glossary.md         术语表
```

## 相关文件

- [AGENTS.md](../AGENTS.md)：仓库维护约束（构建命令、bekBundled 契约、验证清单）。
- [README.md](../README.md)：项目主页（中英双语：安装、隐私、构建一句话说明）。

## 维护约定

- 根 README 回答"怎么装、隐私影响是什么"；docs/ 回答"怎么实现、怎么改"。同一主题两边都出现时，README 从使用视角写，docs 从代码结构写。
- 翻译服务的计费、限流与可用性由外部服务商决定，文档只写模组侧行为。
- 反射访问的游戏内部成员（ChatFragment / JoinDialog / UI 字段）与 v159 绑定；涉及这些区域的改动必须先过[测试指南](testing.md)的手测清单。
