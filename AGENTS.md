# ForeignServerTranslator 开发指南（AGENTS.md）

本文件面向在本仓库工作的 AI 代理与人类协作者。
面向人类的分类文档（架构 / 开发 / 发布 / 测试 / 术语表）在 [`docs/`](docs/README.md)，两者冲突时以本文件为准。
当本文件与上层工作区（`ForeignServerTranslator` 所在目录的上一级）的 AGENTS.md 冲突时，以更贴近 Mindustry 模组任务的上层规范为准；本文件负责 fst 特有的翻译链与 Neon 同步纪律。

## 项目定位

- fst 是 Mindustry **纯客户端翻译辅助模组**：在服务器列表标记外语服务器后，自动翻译其聊天、服务器 UI 文本、世界文字与地图标记；发送消息也可译为目标语言。服务器不需要安装，未标记的服务器行为与原版完全一致。
- 本仓库是 Neon 聚合模组中子模组 `fst` 的**真源**（`Neon/tools/submods.json` 的 `localPath` 指向本仓库）。同步方向永远是：本仓库 → Neon（由 `tools/update_submods.py` 执行）。
- 翻译会把文本发送到外部服务（默认 Microsoft Translator，可选 OpenAI 兼容端点）；改动提示词或数据流时注意 README 中的隐私承诺不被破坏。

## 文件结构

```text
src/main/java/foreignservertranslator/    模组逻辑（见下表）
src/main/java/mindustry/ui/fragments/     TranslatorChatFragment：游戏内部包扩展，Neon 同步经 extraJavaDirs 收编
src/main/resources/bundles/               模组自身文案（en / zh_CN / zh_TW，key 前缀 fst.*）
src/main/resources/fst-bundles/           内嵌的 35 语言 Mindustry 游戏 bundle（OpenAI 术语表用，非模组文案）
mod.json / build.gradle                   描述文件与构建（版本号需两处手动同步）
.github/workflows/release.yml             v* tag 触发的 Release CI
dist/                                     deploy 产物（gitignore）
```

`foreignservertranslator` 包内的主要类：

| 类 | 职责 |
| --- | --- |
| `ForeignServerTranslatorMod` | 入口：init 顺序与 installUi（五个 UI 挂载点） |
| `TranslatorFeature` | 核心：标记集合、翻译判定、上下文与 bundle 术语、聊天事件 |
| `TranslatorUI` | `Vars.ui` 的覆写包装（反射复制字段），服务器 UI 文本的克隆展示 |
| `TranslatorChatFragment` | 聊天框替换实现（位于 mindustry 包），收发翻译与占位管理 |
| `JoinDialogButtonPatcher` | 服务器列表眼睛标记按钮（反射） |
| `WorldTextTranslator` / `MarkerTranslator` | 世界文字 / 地图标记的译文替换 |
| `TranslationService` / `MarkerTranslationService` | Microsoft 与 OpenAI 双服务（后者配置独立） |
| `TranslatorCache` / `TokenStats` / `LanguageCatalog` | 缓存 / token 统计 / 语言目录 |

## 构建命令

```powershell
.\gradlew.bat clean deploy    # 发布产物：jarMerged + zipMerged（含 classes.dex）→ dist/ 与 ../构建/
.\gradlew.bat compileJava     # 只编译检查
.\gradlew.bat jarLocalDev     # 本地 dev jar → ../构建/ForeignServerTranslator/
```

- 无自动化测试任务（`test` 是空任务）；验证走 [docs/testing.md](docs/testing.md) 手测清单。
- 编译期 Mindustry/Arc 依赖解析与 D8 探测见 [docs/development.md](docs/development.md)；产物链与 Release 规则见 [docs/release.md](docs/release.md)。
- 产物约定：`deploy` 同时复制到 `dist/` 与工作区 `构建/ForeignServerTranslator/`（带版本号）；`jar` 任务的桌面 zip 无 dex，不可分发。

## 代码约束

- 未标记服务器必须零影响：所有钩子在 `shouldTranslateWorldText` / `isCurrentServerForeign` 判定失败时早退，保持原版行为。
- 反射面（ChatFragment 私有字段、JoinDialog 字段、UI 字段复制）与 v159 绑定，每个反射点必须 try-catch 降级；聊天钩子失败必须走 `disable()` 永久回退原版发送。
- 用户可见文案走 `bundles/bundle*.properties` 的 `fst.*` key，en / zh_CN / zh_TW 三份同步改；不要把模组文案加进 `fst-bundles/`。
- 异步回调统一 `Cons<String>` 成功 + `Cons<Throwable>` 失败，经 `Core.app.post()` 回主线程。
- 翻译发送路径"失败不发送"：`interceptSend` 只有在翻译成功后才 `Call.sendChatMessage`，不要改回先发后补译。
- 字节码目标保持 Java 11（`options.release.set(11)`），不要随 JDK 提升。

## bekBundled 契约（Neon 聚合）

- 主类必须保留 `public static boolean bekBundled` 与 `public void bekBuildSettings(SettingsMenuDialog.SettingsTable)`；`ui.settings.addCategory` 必须包在 `if(!bekBundled)` 里。
- 本仓库在 Neon 的同步配置是 `injectBekHooks: false`：契约由本仓库手写维护，同步脚本不注入、只原样拷贝（`mindustry/ui/fragments` 包与 `fst-bundles` 走 `extraJavaDirs` / `extraResourceDirs`）。
- 破坏契约成员或守卫会直接导致 Neon 聚合态出现重复设置分类；改完主类后回 Neon 跑 `python tools/update_submods.py --check` 确认可同步。

## 验证清单

改动后至少过一遍：

1. `.\gradlew.bat clean deploy` 构建成功（含 `dexAndroid`，需 D8 可用）。
2. 独立安装进入主菜单无 `failed to install UI hooks` 日志；未标记服务器行为与原版一致。
3. 标记一台服务器后：收到聊天出现 `=>` 占位与译文、发送翻译成功、失败不发送。
4. 服务器 UI 文本出现左侧克隆面板；MessageBlock 悬停有译文；地图标记被替换。
5. Neon 聚合形态：在 Neon 侧同步后设置出现在 Neon 总设置页且无重复分类。

## 提交规范

- 提交信息用 `<scope>: <change>` 或模块前缀风格（仓库现状如 `docs: rewrite README around user benefits`、`ForeignServerTranslator: add zh_TW localization`、`fix: use v159 showLabel flags overload`）。
- 版本号改动单独成提交：`mod.json` 与 `build.gradle` 两处同步改，提交信息注明新版本。
- 发版打 `v*` tag（如 `v1.2.1`），CI 自动出 Release；不要在 CI 之外手动传中间产物（桌面 zip、`-android.jar`）到 Release。

## 文档索引

- [docs/README.md](docs/README.md)：文档导航。
- [docs/architecture.md](docs/architecture.md)：入口、UI 挂载点、聊天数据流、翻译服务、Neon 聚合形态。
- [docs/development.md](docs/development.md)：环境、命令、反射纪律。
- [docs/release.md](docs/release.md)：版本号、deploy 任务链、CI 与 Release 资产安全。
- [docs/testing.md](docs/testing.md)：手测清单与反射回归重点。
- [docs/glossary.md](docs/glossary.md)：术语表。
