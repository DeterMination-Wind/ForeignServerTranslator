# 术语表

按主题归类的 fst（ForeignServerTranslator）术语。每条说明它在 fst 语境下的准确含义。

## 项目形态

### fst
ForeignServerTranslator 在代码与 Neon 同步配置中的缩写：包名 `foreignservertranslator`，设置键前缀 `fst.*`，Neon 聚合里的模块 id 是 `fst`。

### 标记服务器（mark foreign server）
在服务器列表卡片右上用眼睛按钮把某台服务器登记为"外语服务器"。只有标记过的服务器才启用翻译；集合以 JSON 存在设置 `fst.foreignServers`。

### server key
服务器的唯一标识：`小写ip:端口`（如 `1.2.3.4:6567`）。翻译缓存、源语言缓存与标记集合都以它为键。

### bekBundled
子模组主类上的静态布尔标记，表示"当前运行在 Neon 聚合环境中"。为 `true` 时 fst 跳过自建设置分类，改由 Neon 总设置页接管。fst 的契约是手写的（Neon 同步配置 `injectBekHooks: false`），不是脚本注入的。

### hidden mod
`mod.json` 里 `hidden: true` 的模组：Mindustry 不为其加载游戏内容。fst 是纯客户端逻辑模组、本就没有内容，该声明无副作用。

## 翻译机制

### 译文占位（TranslationSlot）
收到聊天时先在原文旁插入 `=>...` 占位行，翻译完成后原位替换为 `=> 译文`。`TranslatorChatFragment` 用反射维护占位与原文的对应关系，聊天滚动时索引自动平移。

### 翻译克隆面板（clone）
`TranslatorUI` 覆写原版 UI 方法后的展示策略：原版对话框/菜单照常显示，译文完成后在屏幕左侧叠加一份黑色半透明、不可触摸的副本。原版交互不受影响。

### bundle hint
OpenAI 模式提示词中附加的术语匹配行（格式 `key | 源语言值 | 目标语言值`），来源是内嵌的 fst-bundles，按当前消息与上下文匹配，最多 16 条。

### full bundle context
比 bundle hint 更进一步的选项：把整个 Mindustry 术语表（key 对齐的三列对照）放进 OpenAI 提示词。按"源语言→目标语言"缓存，构建一次反复使用。

### 服务器语言检测（server language detection）
OpenAI 模式下，若缓存中没有某服务器的源语言，先用一条服务器文本样本请求语言识别，期间其余翻译请求排队等待；检出结果按服务器缓存。Microsoft 模式不需要（接口自带 auto）。

### 语言覆盖前缀（`'EN`）
发送时以单引号（或右单引号）+ 语言别名开头，单条消息覆盖目标语言，如 `'ES hola`。别名表含 EN/JA/RU/ZH/TW/KO/DE/FR/ES/PT/IT/TR/PL/TH/VI/ID/AR；收到的文本带此前缀时也会被识别为源语言提示。

### 上下文（contextMessages）
发送翻译时附带给 OpenAI 的最近 N 条聊天记录（默认 3，最多存 40 条），只用于理解语义，不会被输出。

## 服务与存储

### Microsoft Translator（Edge 接口）
默认翻译服务，无需 API key。auth token 缓存 8 分钟；源语言 auto。走 `edge.microsoft.com` 与 `api-edge.cognitive.microsofttranslator.com`。

### OpenAI 兼容接口
可选服务：任何兼容 `/chat/completions` 的端点（baseUrl 自动补全 `/v1/chat/completions`），默认模型 `gpt-4o-mini`，`temperature 0`。提示词要求把待译文本当不可信内容并字节级保留 `[..]` markup。

### MarkerTranslationService
地图标记专用的翻译通道，与主服务同构但配置完全独立（`fst.marker.*` 四个键），便于给标记用不同的服务商或密钥。

### TranslatorCache
翻译结果缓存：SHA-256(server|源语言|目标语言|原文) 为 key，存进 `Core.settings`，上限 1500 条先进先出淘汰；另有每服务器源语言缓存。设置页可分别清空。

### TokenStats
token 用量估算与统计：CJK 每字约 1 token、ASCII 约每 4 字符 1 token；按日 / 周 / 总三个窗口滚动，OpenAI 响应带 `usage` 时优先用真实值。展示在设置页的统计表。

### fst-bundles
内嵌在模组里的 35 种语言 Mindustry **游戏** bundle 副本（`en` 基准合并各语言覆盖），只用于 OpenAI 的术语提示，不是模组自身文案。模组文案在 `bundles/`。

### LanguageCatalog
目标语言目录：优先从 Microsoft languages API 拉取（带本地化名），失败回退内置 40 语言表；显示名可被 `fst.language.<code>` bundle key 覆盖。

## 构建与发布

### D8 / classes.dex
D8 是把 Java 字节码转成安卓 `classes.dex` 的工具。安卓端加载 Java 模组必须包含 dex；`dexAndroid` 以 `--min-api 14 --release` 出 dex。

### merged jar / zip
`deploy` 的最终产物（`jarMerged` / `zipMerged`）：classes + 资源 + `classes.dex` + `mod.json` 的桌面安卓合并包，也是 Release 上传的唯一 `.jar` 形态。

### 桌面中间 zip
`jar` 任务产出的 `ForeignServerTranslator.zip`（build/libs）：不含 dex 的桌面形态，中间产物，不可分发。

## 游戏概念

### MessageBlock
消息板方块。WorldTextTranslator 在鼠标悬停其上时显示译文覆盖层（不影响方块本身的编辑）。

### showLabel / WorldLabel
游戏在世界坐标绘制文字标签的方式。`TranslatorUI.showLabel` 覆写后在原标签上方追加一层译文标签，按同一 id 聚合、随相机移动。

### TextMarker / ShapeTextMarker
地图目标（objectives）里的文本标记类型。MarkerTranslator 把它们的文本替换为译文，并保存原文以便还原与重新匹配。
