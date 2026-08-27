# 开发指南

环境、日常构建命令与代码纪律。仓库级硬性约束（提交规范、bekBundled 契约、验证清单）在根目录 [AGENTS.md](../AGENTS.md)，两者冲突时以 AGENTS.md 为准。

## 环境

- JDK 17 运行 Gradle（CI 用 Temurin 17）；产物字节码锁定 **Java 11**（`options.release.set(11)`），与 Neon 的 Java 17 字节码不同，改动时不要提升。
- Gradle 8.14.3（wrapper 自带）。
- Windows 下命令请用 PowerShell 7（`pwsh`）。
- 编译期 Mindustry/Arc 为 `compileOnly`，按以下顺序解析（见 `build.gradle`）：
  1. `-PmindustryJar=<路径>` 或环境变量 `MINDUSTRY_JAR` 指定的 jar；
  2. rootProject 的 `:core` 子项目（本仓库通常没有）；
  3. Gradle 缓存中的 `com.github.Anuken.Mindustry/core/<v159>` 与 `com.github.Anuken.Arc/arc-core/<4d9760e264>`；
  4. 都没有时退回 JitPack `v159`。
- 安卓构建需要 D8，探测顺序：`D8_PATH` → `ANDROID_SDK_ROOT` / `ANDROID_HOME` 下的 `build-tools`（取版本最高的）→ 工作区根的 `commandlinetools-win-*` 目录。都没有时 `dexAndroid` 直接失败。

## 常用命令

```powershell
# 完整发布产物（桌面+安卓合并 jar/zip，含 classes.dex），日常验证首选
.\gradlew.bat clean deploy

# 只编译检查
.\gradlew.bat compileJava

# 单独出某个形态
.\gradlew.bat jar            # 桌面 zip（无 dex，中间产物）
.\gradlew.bat jarAndroid     # 安卓 jar（含 dex）
.\gradlew.bat dexAndroid     # 只出 classes.dex
```

说明：

- `deploy` = `jarMerged` + `zipMerged`，详见[版本与发布](release.md)。
- `build` 会自动追加 `jarLocalDev`，产出 `../构建/ForeignServerTranslator/ForeignServerTranslator-dev.jar`。
- 仓库**没有测试源码集**，`test` 任务是 java 插件的默认空任务，不起验证作用；验证见[测试指南](testing.md)。

## 代码风格要点

- 跟随 Mindustry 官方风格：大括号与语句同行、单行 `if(...)...` 早退、工具类用 `final class` + 私有构造。
- 设置键用 `public static final String` 常量集中声明（`TranslatorFeature` / `MarkerTranslationService`）。
- 异步回调统一 `Cons<String> success, Cons<Throwable> failure` 双回调，内部经 `Core.app.post()` 切回主线程（`deliverSuccess` / `deliverFailure`）。
- 用户可见文案一律走 `src/main/resources/bundles/bundle.properties` + `bundle_zh_CN.properties` + `bundle_zh_TW.properties` 三份的 `fst.*` key，**三份同步修改**，不硬编码。
- 注意区分两类资源：`bundles/` 是模组自身文案；`fst-bundles/` 是内嵌的 Mindustry 游戏 bundle 副本，只用于 OpenAI 术语提示，不要往里加模组文案。

## 反射纪律

仓库有三处版本敏感的反射面，改动必须遵守：

1. **TranslatorChatFragment**：反射访问原版 `ChatFragment` 的私有字段与 `sendMessage`。任何异常走 `disable()`——永久停用翻译钩子并回退原版发送，不允许反复抛错。
2. **JoinDialogButtonPatcher**：反射读取 `JoinDialog` 的服务器列表字段，并把监听器闭包里的 `Host` 抠出来；字段缺失或访问失败只记一次错误日志。
3. **TranslatorUI.wrap**：反射复制 `UI` 全部非 static/final 字段；版本升级后字段布局变化会直接抛异常，由 `installUi()` 的 try-catch 兜底。

升级 Mindustry 版本后这三处是回归重点，见[测试指南](testing.md)。

## 调试建议

- 模组日志统一带 `ForeignServerTranslator` 前缀，先按前缀过滤。
- OpenAI 模式会把最终提示词完整打到日志（`[SYSTEM]` / `[USER]` 两段），检查 prompt 组装（bundle hints、上下文、markup 规则）直接看它。
- bundle hint 扫描、服务器语言检测、Microsoft 目标语言覆盖都有 `[Info]` 日志；"检测不到语言"或"术语没匹配上"先看这几行。
- 翻译请求失败会在日志出现 `translation request failed.`，注意错误回调是异步的，游戏内表现为占位/克隆面板显示失败文案。
