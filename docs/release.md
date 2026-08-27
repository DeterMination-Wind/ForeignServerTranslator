# 版本与发布

fst 的发版规则、构建产物链与 CI 分工。原则：**版本号与构建都在本地完成，CI 只负责在 tag 推送后生成 GitHub Release**。

## 版本号体系

- 语义化版本，tag 只使用 `v*`（如 `v1.2.1`）；历史 tag 从 `v1.0.0` 到 `v1.2.1`。
- 版本号写在哪里：`mod.json` 的 `version` 与 `build.gradle` 的 `version`，**手动同步修改**（没有 Neon 那样的版本脚本）。当前为 `1.2.1`。
- `mod.json` 的 `name` 固定为 `ForeignServerTranslator-dev`（工作区本地开发身份约定），发版不改它。

## 发布前本地必做步骤

1. 把 `mod.json` 与 `build.gradle` 的版本号改成目标版本并提交。
2. 打 tag：`git tag v<版本>` 并推送。
3. （可选，验证用）本地完整构建：
   ```powershell
   .\gradlew.bat clean deploy
   ```
   需要 D8 可用（见[开发指南](development.md)）；也可以直接依赖 CI 出包。

## 构建产物链

`deploy` 背后的任务链：

```text
classes ──► d8InputJar ──► dexAndroid ──► jarMerged ──► zipMerged ──► dist/ + 构建/
             (仅 class，      (d8 --min-api   (classes+resources  (同内容 zip)
              无副作用)        14 --release)   +classes.dex+mod.json)
```

- `deploy` = `jarMerged` + `zipMerged`，两个任务完成后自动复制到两处：
  - `dist/ForeignServerTranslator.jar` / `dist/ForeignServerTranslator.zip`
  - `../构建/ForeignServerTranslator/ForeignServerTranslator-<版本>.jar` / `.zip`
- `jar` 任务的 `ForeignServerTranslator.zip`（build/libs）是**桌面中间产物，不含 `classes.dex`**，永远不要当作可分发文件；安卓可用性以是否含 `classes.dex` 为准。
- `jarAndroid`（`-android.jar`）与 `d8InputJar`（`-d8-input.jar`）是中间产物，只存在于 build 目录。
- `jarLocalDev` 产出本地开发 jar `ForeignServerTranslator-dev.jar` 到 `../构建/ForeignServerTranslator/`，`build` 后自动执行。
- 无运行时依赖（Mindustry/Arc 都是 `compileOnly`），合并包内容就是 classes + 资源 + dex + `mod.json`。

## CI（`.github/workflows/release.yml`）

触发：推送 `v*` tag 或手动 dispatch。流程：

1. checkout + Temurin 17 + Gradle + Android SDK（build-tools 34.0.0）。
2. 下载官方 `Mindustry.jar` v159 到 `.ci/`，以 `-PmindustryJar` 注入编译（绕开 JitPack，构建可复现）。
3. `clean deploy`，把 `dist/` 产物改名为 `ForeignServerTranslator-<tag>.jar` / `.zip` 上传 GitHub Release（`softprops/action-gh-release`，自动生成 release notes）。

## Release 资产安全规则

Mindustry 游戏内安装器会取 Release API 返回的**第一个 `.jar`**，且不按操作系统挑资产。因此：

- 一个 Release 必须有且只有一个 `.jar` 资产，即 `jarMerged` 产物（含 `mod.json` + 桌面主类 + `classes.dex`）；`ForeignServerTranslator-<tag>.zip` 是同一内容的压缩形态，可一并上传。
- 严禁把 `-android.jar`、`-d8-input.jar`、桌面中间 zip 等其他 jar/zip 形态传上 Release。
- 发布后用 API 复查：
  ```bash
  gh release view <tag> --json assets
  ```
  发现多余 `.jar` 立即删除。
