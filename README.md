# Foreign Server Translator / 外语服务器翻译

## 中文

> 让外语服务器中的聊天、目标和世界文字更容易理解。

Foreign Server Translator 是一个 Mindustry 客户端翻译辅助模组。你可以在服务器列表中标记需要翻译的服务器，进入后再按自己的目标语言阅读聊天、服务器界面、世界文字和地图目标。

它适合经常加入外语服务器、希望降低沟通门槛的玩家。服务器不需要安装，普通服务器也不会被自动翻译；只有你主动标记的服务器才会启用。

### 安装与配置

从 Release 下载模组包，放入 Mindustry 的 mods 目录并启用。进入 设置 → 模组 → Foreign Server Translator，选择翻译服务和目标语言，然后在多人服务器列表中标记目标服务器。

### 隐私

启用翻译后，相关聊天、界面、世界文字和地图标记会发送到你选择的翻译服务。默认服务为 Microsoft Translator；使用 OpenAI 兼容接口时，文本会发送到你填写的地址和密钥对应的服务。请在使用前确认服务商的隐私政策。

### 构建

~~~powershell
.\gradlew.bat deploy
~~~

## English

> Make chat, objectives, and world text easier to understand on foreign-language servers.

Foreign Server Translator is a client-side translation helper for Mindustry. Mark a server in the server list, choose a target language, and read translated chat, server UI text, world text, and map objectives when you join it.

It is intended for players who often join foreign-language servers. The server does not need the mod, and ordinary servers are not translated unless you mark them yourself.

### Install and configure

Download the mod package from Releases, put it in Mindustry's mods directory, and enable it. Open Settings → Mods → Foreign Server Translator, choose a service and target language, then mark the servers that should use translation.

### Privacy

When enabled, relevant chat, UI, world-text, and map-marker text is sent to the translation service you selected. The default service is Microsoft Translator; OpenAI-compatible mode sends text to the endpoint configured with your key. Review the provider's privacy policy before use.

### Build

~~~powershell
.\gradlew.bat deploy
~~~

## 文档 / Documentation

架构、开发、发布、测试与术语表见 [docs/README.md](docs/README.md)。Architecture, development, release, testing, and glossary docs live in [docs/README.md](docs/README.md).
