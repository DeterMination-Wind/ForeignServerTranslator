# Foreign Server Translator / 外语服务器翻译 (Mindustry Mod)
<h1 align="center">
  <a href="https://github.com/DeterMination-Wind/ForeignServerTranslator/releases/latest"><img src="https://img.shields.io/github/v/release/DeterMination-Wind/ForeignServerTranslator?display_name=release&label=Latest%20Release&color=green"></a>
  <a href="https://github.com/DeterMination-Wind/ForeignServerTranslator/releases"><img src="https://img.shields.io/github/downloads/DeterMination-Wind/ForeignServerTranslator/total?label=Downloads&color=blue"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/DeterMination-Wind/ForeignServerTranslator?label=License"></a>
  <a href="https://github.com/DeterMination-Wind/ForeignServerTranslator"><img src="https://img.shields.io/github/stars/DeterMination-Wind/ForeignServerTranslator?style=flat&label=Star%20this%20mod!&color=yellow"></a>
</h1>

- [中文](#中文)
- [English](#english)

## 中文

### 简介

Foreign Server Translator 是一个 Mindustry 纯客户端 Java 模组，用来在外语服务器中自动翻译聊天。

它不会修改服务器，也不需要服务器安装。玩家在多人服务器列表中把某个服务器标记为外语服务器后，进入该服务器时会启用聊天翻译逻辑。

### 功能

- 在多人服务器卡片上增加外语服务器开关按钮。
- 对已标记服务器启用聊天翻译，不影响普通服务器。
- 读取其他玩家的聊天消息并翻译成本地目标语言，译文会显示在原消息下方。
- 翻译请求发出后先显示占位行 `=>...`，翻译完成后替换该行，避免异步延迟导致译文错位。
- 拦截自己按 Enter 发送的聊天，翻译成服务器语言后再发送。
- 默认发送目标语言为英文；也可以用 `'RU text`、`'JP text`、`'JR text` 等语言代码临时指定目标语言。
- 语言代码前缀只影响当前消息；OpenAI prompt 与 Microsoft 翻译目标都会按本次前缀临时覆盖。
- 保留 `/t ` 与 `/a ` 聊天前缀。
- 默认使用 Microsoft Translator。
- 可填写 OpenAI 兼容接口的 `base_url`、`apikey`、`model` 来改用 AI 翻译。
- OpenAI 模式会附带可配置数量的前文消息，默认 3 条。
- 可选启用 Mindustry bundle key 匹配，把匹配到的本地化 key 作为术语提示加入 Prompt。
- 设置界面支持中英文 i18n。
- 语言选择项会自动读取 Microsoft 支持的语言列表，失败时使用内置回退列表。
- 统计输入/输出 token 用量，显示 1 天、1 周、总计三列。

### 安装

1. 从 GitHub Releases 下载 `ForeignServerTranslator.jar`。
2. 将文件放入 Mindustry 的 `mods` 目录。
3. 重启游戏并启用该模组。

安卓端同样使用 Release 中的 `ForeignServerTranslator.jar`，该包包含 `classes.dex`。

### 使用

1. 打开多人服务器列表。
2. 在目标服务器卡片上点击外语服务器按钮。
3. 进入该服务器后，其他玩家消息会自动翻译并显示在原消息下方。
4. 直接发送中文消息时，模组会先翻译成默认发送目标语言再发出。
5. 需要临时指定目标语言时，在消息前加语言代码，例如：

```text
'RU 你好
'JP 你好
'JR 你好
```

### 设置

进入 `设置 -> 模组 -> 外语服务器翻译`：

- `OpenAI 兼容接口 Base URL`：留空时使用 Microsoft Translator。
- `OpenAI 兼容接口 API Key`：留空时使用 Microsoft Translator。
- `OpenAI 兼容接口模型`：OpenAI 兼容接口使用的模型名。
- `收到消息翻译为`：其他玩家消息的译文语言。
- `默认发送目标语言`：自己发送消息时默认翻译成的语言。
- `OpenAI 前文消息数`：传给 AI 的历史聊天条数。
- `将匹配到的 bundle key 加入 OpenAI 提示词`：把匹配到的 Mindustry 本地化 key 作为翻译提示。
- `Token 用量`：显示输入/输出 token 的 1 天、1 周、总计统计。

### 隐私说明

启用翻译时，聊天文本会发送给你选择的翻译服务。默认服务为 Microsoft Translator；如果你配置了 OpenAI 兼容接口，文本会发送到你填写的接口地址。

### 构建

```bash
./gradlew deploy
```

主要输出：

- `dist/ForeignServerTranslator.jar`
- `dist/ForeignServerTranslator.zip`
- `../构建/ForeignServerTranslator/ForeignServerTranslator-<version>.jar`
- `../构建/ForeignServerTranslator/ForeignServerTranslator-<version>.zip`

---

## English

### Overview

Foreign Server Translator is a client-side Java mod for Mindustry that translates chat on marked foreign-language servers.

It does not modify the server and does not require server-side installation. Mark a server as foreign-language in the multiplayer server list, then the mod enables chat translation when you join it.

### Features

- Adds a foreign-language toggle button to multiplayer server cards.
- Enables translation only for marked servers.
- Translates messages from other players and shows the translation under the original message.
- Shows a `=>...` placeholder immediately and replaces it when the async translation finishes, keeping translations aligned with their source messages.
- Intercepts your chat after pressing Enter, translates it to the server language, then sends the translated message.
- Defaults outgoing translation to English; language-code prefixes such as `'RU text`, `'JP text`, and `'JR text` override the target language for one message.
- Language-code prefixes affect only the current message; the OpenAI prompt and Microsoft translation target are temporarily overridden for that send.
- Preserves `/t ` and `/a ` chat prefixes.
- Uses Microsoft Translator by default.
- Supports OpenAI-compatible translation by setting `base_url`, `apikey`, and `model`.
- Sends configurable previous chat context to OpenAI-compatible models; default is 3 messages.
- Optional Mindustry bundle-key hint matching for better terminology in AI translation prompts.
- Bilingual settings UI.
- Language options are populated from Microsoft's supported translation languages, with a built-in fallback list.
- Tracks input/output token usage for 1 day, 1 week, and total.

### Installation

1. Download `ForeignServerTranslator.jar` from GitHub Releases.
2. Put it into Mindustry's `mods` directory.
3. Restart the game and enable the mod.

Android uses the same `ForeignServerTranslator.jar` from Releases; it includes `classes.dex`.

### Usage

1. Open the multiplayer server list.
2. Click the foreign-language toggle on the target server card.
3. Join the server; messages from other players will be translated under the original line.
4. Send chat normally; the mod translates your message to the default outgoing language before sending.
5. Prefix a message with a language code to override the target language for that message:

```text
'RU Hello
'JP Hello
'JR Hello
```

### Settings

Open `Settings -> Mods -> Foreign Server Translator`:

- `OpenAI compatible base URL`: leave empty to use Microsoft Translator.
- `OpenAI compatible API key`: leave empty to use Microsoft Translator.
- `OpenAI compatible model`: model name used by OpenAI-compatible translation.
- `Translate received chat to`: target language for incoming translations.
- `Default language to send`: default language for outgoing chat.
- `OpenAI context messages`: number of previous messages sent as context.
- `Add matched bundle keys to OpenAI prompt`: adds matched Mindustry bundle keys as terminology hints.
- `Token usage`: input/output token usage for 1 day, 1 week, and total.

### Privacy

When translation is enabled, chat text is sent to the selected translation service. The default service is Microsoft Translator. If you configure an OpenAI-compatible endpoint, text is sent to the endpoint you provide.

### Build

```bash
./gradlew deploy
```

Outputs:

- `dist/ForeignServerTranslator.jar`
- `dist/ForeignServerTranslator.zip`
- `../构建/ForeignServerTranslator/ForeignServerTranslator-<version>.jar`
- `../构建/ForeignServerTranslator/ForeignServerTranslator-<version>.zip`
