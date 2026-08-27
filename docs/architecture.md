# 架构总览

改 `src/` 下的任何代码前先读本文。它解释 ForeignServerTranslator（fst）如何把"已标记的外语服务器"上的聊天、服务器 UI 文本、世界文字和地图标记翻译成玩家的目标语言。玩家视角的安装与隐私说明见[根 README](../README.md)。

## 定位与不变式

1. **纯客户端**：服务器不需要安装任何东西；未标记的服务器完全不感知模组存在。
2. **按服务器启用（opt-in）**：只有玩家在服务器列表里用眼睛按钮标记过的服务器才启用翻译（集合存于设置 `fst.foreignServers`）。
3. **失败降级不崩溃**：UI 挂载整体 try-catch；聊天钩子反射失败时永久回退原版发送行为（`disable()`）。

## 入口与生命周期

`mod.json` 的 `main` 指向 `foreignservertranslator.ForeignServerTranslatorMod`。流程：

1. **init()**：依次调用 `TranslatorFeature.init()`（设置默认值、语言别名表、从设置加载已标记服务器集合、`TranslatorCache.init()`、监听 `ClientPreConnectEvent` 与 `PlayerChatEvent`）、`MarkerTranslator.init()`、`TokenStats.init()`。
2. **installUi()**：`init()` 末尾直接调用一次，并挂 `ClientLoadEvent` 兜底；`installed` 标志保证幂等。headless 或 UI 未就绪时跳过；任何 `Throwable` 只记日志。
3. **挂载顺序**（都在 `installUi()` 内）：
   - 构造 `TranslatorChatFragment` 并 `installOver()` 换掉 `Vars.ui.chatfrag`；
   - `Vars.ui = TranslatorUI.wrap(original)`——反射复制 `UI` 的全部非 static/final 字段到子类实例；
   - `JoinDialogButtonPatcher.install()`；
   - `WorldTextTranslator.install()`；
   - `MarkerTranslator.install()`；
   - `if(!bekBundled) Vars.ui.settings.addCategory("@fst.settings", Icon.chat, this::bekBuildSettings)`。

## 五个 UI 挂载点

| 挂载点 | 类 | 机制 | 覆盖内容 |
| --- | --- | --- | --- |
| 聊天框 | `mindustry.ui.fragments.TranslatorChatFragment` | 继承 `ChatFragment`，`installOver()` 原地替换；反射访问其私有字段（`shown`/`fadetime`/`scrollPos`/`messages`/`chatfield`/`history`）与 `sendMessage` 方法 | 收到的玩家消息、服务器系统聊天行、发送翻译 |
| 服务器 UI 文本 | `foreignservertranslator.TranslatorUI` | `wrap()` 后成为 `Vars.ui`，覆写 `showLabel`/`showText`/`showInfo`/`showInfoText`/`showTextInput`/`announce`/`showInfoToast`/`showInfoPopup`/`showMenu`/`showFollowUpMenu` | 对话框、公告、toast、菜单、输入框提示 |
| 服务器列表 | `foreignservertranslator.JoinDialogButtonPatcher` | 反射读 `JoinDialog` 字段，`Trigger.update` 每帧给可见服务器卡片加眼睛开关 | 标记 / 取消标记外语服务器 |
| 世界文字 | `foreignservertranslator.WorldTextTranslator` | `Trigger.update` 中鼠标悬停 `MessageBlock` 时显示译文覆盖层；`TranslatorUI.showLabel` 覆写在世界标签上方追加译文层 | 消息板、世界标签 |
| 地图标记 | `foreignservertranslator.MarkerTranslator` | `Trigger.draw` 遍历 `state.markers` 与目标 `markers`，替换 `TextMarker` / `ShapeTextMarker` 文本（原文保存在 `originalTexts`） | 地图目标 / 标记文本 |

`TranslatorUI` 的克隆展示策略：先按原样显示原版 UI，翻译全部完成后在屏幕左侧叠加一份**翻译克隆面板**（黑色半透明、不可触摸），原版交互不受影响。`PendingGroup` 把标题 + 正文 + 每个菜单选项的翻译聚合成一次展示。

## 聊天翻译数据流

- **收到玩家消息**：`PlayerChatEvent` → `onPlayerMessage()`——过滤自己与空消息；`recordChat()` 存入上下文（最多 40 条）；`reserveTranslationSlot()` 在原文旁插入 `=>...` 占位；翻译成功后占位替换为 `=> 译文`，失败显示失败文案。
- **服务器系统聊天行**：`TranslatorChatFragment.addMessage()` 判定 `shouldTranslateServerText()` 后延迟一帧调用 `translateServerChatLine()`——最多 3 个并发（超出退避重试），并用 15 秒的 `recentPlayerLines` 窗口避免把刚发出的玩家消息再翻一遍。
- **发送**：覆写 `toggle()`，在收起聊天（桌面第二次回车）或移动端提交时走 `interceptSend()`——未标记服务器或不可翻译消息反射调用原版 `sendMessage()`；否则 `parseOutgoing()` 处理 `/t` `/a` 前缀与 `'XX` 语言覆盖后翻译，**成功才 `Call.sendChatMessage()`**，失败提示且不发送。
- **是否翻译的判定**（`TranslatorFeature.shouldTranslateWorldText()`）：空文本、本地 bundle 引用（`@key` 形式）不译；带 `'XX` 语言提示的文本必译；其余仅在当前服务器已标记时翻译。

## 翻译服务与缓存

- **TranslationService**（聊天 / UI / 世界文字共用）：
  - 默认 **Microsoft Translator**（Edge 免费接口）：auth token 缓存 8 分钟，源语言 auto。
  - 可选 **OpenAI 兼容接口**：baseUrl 自动补全为 `<base>/v1/chat/completions`，`temperature 0`，系统提示词要求把待译文本当不可信内容（防注入）并**字节级保留 `[..]` markup**。
- **MarkerTranslationService**：地图标记专用通道，与主服务同构但配置独立（`fst.marker.*`）。
- **上下文**（`TranslationContext`，仅 OpenAI 模式附带）：最近 `contextMessages` 条聊天（默认 3）；bundle 术语提示（`bundleHints`，最多 16 条）；完整 bundle 术语表（`fullBundleContext`，按 source→target 缓存）。术语来源是内嵌的 `fst-bundles`（35 种语言的 Mindustry 游戏 bundle 副本，`en` 基准合并各语言覆盖），字符集启发式 `detectBundleLanguage()` 判断源语言。
- **服务器语言检测**：OpenAI 模式下若缓存中没有该服务器的源语言，先用样本调 `detectLanguage()`，期间请求挂在 `pendingServerTranslations`，检出后统一放行；Microsoft 模式直接 auto。
- **TranslatorCache**：SHA-256(server|源语言|目标语言|原文) 为 key，翻译结果（上限 1500 条，先进先出淘汰）与每服务器源语言都存 `Core.settings`；设置页可分别清空。
- **TokenStats**：token 估算（CJK 每字 1，ASCII 约每 4 字符 1），日 / 周 / 总窗口自动滚动；OpenAI 响应优先取 `usage` 字段。
- **LanguageCatalog**：语言目录优先取 Microsoft languages API，失败回退内置 40 语言表；显示名走 `fst.language.<code>` bundle key。

## 设置系统

`TranslatorSettings.build(SettingsMenuDialog.SettingsTable)` 渲染全部设置（自定义 `Setting` 控件：密码框 API Key、语言选择对话框、缓存控制、token 统计表）。设置键：

| 键 | 默认值 | 含义 |
| --- | --- | --- |
| `fst.openAiEnabled` | `false` | 启用 OpenAI 兼容翻译（否则走 Microsoft） |
| `fst.baseUrl` / `fst.apiKey` / `fst.model` | 空 / 空 / `gpt-4o-mini` | OpenAI 接口配置 |
| `fst.incomingLanguage` | `zh-Hans` | 接收内容的目标语言 |
| `fst.outgoingLanguage` | `en` | 发送消息的默认目标语言 |
| `fst.contextMessages` | `3`（0–10） | OpenAI 附带的前文条数 |
| `fst.bundleHints` / `fst.fullBundleContext` | `false` | OpenAI 提示词是否附带术语 |
| `fst.foreignServers` | 空 | 已标记服务器的 JSON 集合（`小写ip:端口`） |
| `fst.marker.openAiEnabled` / `fst.marker.baseUrl` / `fst.marker.apiKey` / `fst.marker.model` | 同上 | 标记翻译独立配置 |

## Neon 聚合形态

fst 是 Neon 聚合模组的子模组（`tools/submods.json` 中 id 为 `fst`），支持**独立运行 / 并入 Neon** 双形态：

- 主类提供 `public static boolean bekBundled` 与 `bekBuildSettings(SettingsMenuDialog.SettingsTable)`，符合 Neon 子模组契约。注意 `injectBekHooks` 为 `false`——契约是**手写**的，不是同步脚本注入的。
- **独立运行**：`bekBundled` 为 `false`，`installUi()` 末尾自建 `@fst.settings` 设置分类。
- **并入 Neon**：`bektools.BekToolsMod` 先 `markBundled("fst", () -> ForeignServerTranslatorMod.bekBundled = true)` 再构造并 `init()`；设置经 `ModuleEntry`（`bektools.section.fst`）挂进 Neon 总设置页，不再自建分类。同步时 `extraJavaDirs` 额外收编 `mindustry/ui/fragments` 包，`extraResourceDirs` 收编 `fst-bundles`。

因此不得删除这两个契约成员，也不得去掉 `addCategory` 上的 `if(!bekBundled)` 守卫。

## 目录速查

```text
src/main/java/foreignservertranslator/    模组全部逻辑：入口、判定、翻译链、服务、缓存、设置
src/main/java/mindustry/ui/fragments/     TranslatorChatFragment：对游戏内部包的扩展（替换 ChatFragment）
src/main/resources/bundles/               模组自身文案（en / zh_CN / zh_TW）
src/main/resources/fst-bundles/           内嵌的 35 语言 Mindustry 游戏 bundle（术语表用，非模组文案）
.github/workflows/release.yml             tag 触发的 Release CI
dist/                                     deploy 产物（jar + zip，gitignore）
```

## 设计约束（务必保持）

- 纯客户端、按服务器 opt-in；未标记服务器的行为必须与原版完全一致（所有钩子先早退）。
- 用户可见文案一律走 `bundles/bundle*.properties` 的 `fst.*` key，不硬编码。
- 反射面（ChatFragment / JoinDialog / UI 字段）与 v159 绑定，每个反射点必须 try-catch 降级；聊天钩子失败回退原版发送。
- 翻译是异步 HTTP，回调经 `Core.app.post()` 回主线程；installUi 失败不允许拖垮游戏。
