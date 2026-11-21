# 多版本结构说明（本仓库）

本仓库用 **common + 版本子项目** 的方式管理同一个 mod 的多个 Minecraft 版本 / loader。
通用方法论见 agent skill `minecraft-multiversion`（`.dsh/skills/minecraft-multiversion/SKILL.md`），
这里只记录本仓库的具体约定。

## 分支

| 分支 | loader | 覆盖版本 | Gradle | 运行 Gradle 的 JVM |
|---|---|---|---|---|
| `fabric/1.20.1-1.20.4` | Fabric (Loom) | 1.20.1 / 1.20.2(+1.20.3) / 1.20.4 | 9.x | 25 |
| `fabric/1.20.5-1.21.11` | Fabric (Loom) | 1.20.5 … 1.21.11 | 9.x | 25 |
| `fabric/26.1+` | Fabric (Loom) | 26.1 / 26.2 / 26.3 | 9.x | 25 |
| `forge/1.20.1` | Forge (ForgeGradle 6) | 1.20.1 | 8.8 | 17 / 21（不能 25） |

不论哪条分支，模组字节码目标都是 **Java 17**（`options.release = 17`），只有 Gradle 进程用的 JVM 不同。

## 目录

Fabric 分支（真·多项目）：

```
settings.gradle        include 'common', '1.20.1', '1.20.2', '1.20.4', ...
common/                src/main/java + src/client/java（splitEnvironmentSourceSets）
1.20.1/ 1.20.2/ ...    build.gradle + gradle.properties（minecraft_version、fabric_api_version、
                       modmenu_version、publish_game_versions）+ src/main/resources/fabric.mod.json
```

Forge 分支（单项目、两个源码目录）：

```
build.gradle           sourceSets.main.java.srcDirs = ['common/src/main/java', '1.20.1/src/main/java']
common/                loader 无关：config 枚举、core、mcver 抽象、minecrafts 界面
1.20.1/                Forge 胶水：@Mod、事件、按键、HudTexts、ForgeConfigSpec、
                       Minecraft1_20_1VersionHelper、src/main/resources
```

## 版本差异放哪

差异只允许出现在 `client/mcver/` 下：

- `IMinecraftVersionHelper` —— 只放真正会变的 API（`setScreen`、按键、`openUri`、`HoverEvent`、
  `CycleButton.Builder`、`MultiLineEditBox`、`LinearLayout` 工厂、HUD 注册）。
- `MinecraftVersionHelper.HELPER` —— 启动时由版本子项目注入 `MinecraftX_Y_ZVersionHelper`。
- 界面和业务代码只调用 `HELPER.*`，禁止 `if (mc == 1.20.1)`。

典型分界点：1.20.2 的 `LinearLayout` 改名（`defaultCellSetting` / `vertical()`）、
`SpacerElement` 1.20.5 才有。

## 构建

```powershell
# Fabric 分支（JDK 25）
$env:JAVA_HOME="C:\Program Files\Javas\JDK25"; .\gradlew.bat build

# Forge 分支（JDK 21）
$env:JAVA_HOME="C:\Program Files\Javas\OpenJDK21"; .\gradlew.bat build
```

产物：

- Fabric：`build/libs/SimpleTextChat-fabric-<mod_version>.jar`
- Forge：`build/libs/text_chat-<mod_version>-all.jar`（jarJar，含 vosk/jna，**这个才是要发布的**）

## 发布

`secrets.json`（已 gitignore）：

```json
{
  "modrinth":   { "token": "mrp_..." },
  "curseforge": { "token": "..." }
}
```

| 平台 | 实现 | 说明 |
|---|---|---|
| Modrinth | Minotaur 2.10.0 | 每个子项目一个 `modrinth` 任务，`loaders` 按分支写 `fabric` / `forge` |
| CurseForge | `publishing.gradle` 里手写 POST | `legacy.curseforge.com/api/projects/{id}/upload-file`，`X-Api-Token`，`gameVersionNames` 用名字 |

```powershell
.\gradlew.bat publishMods -Ppublish_debug=true -Pchangelog="..."   # 只打印元数据
.\gradlew.bat publishMods -Pchangelog="..."                        # 真发布
```

多版本分支的 Modrinth 上传按 `mustRunAfter` 串行，避免多个 25 MB jar 并发超时。

## 移植流程（1.1.1 / 1.1.2 就是这么过来的）

1. 在源分支找到该版本的功能提交区间；`pump 1.1.x` 这类提交通常只改别的子项目的 `gradle.properties`，
   直接 cherry-pick 是空操作。
2. 按功能把目标文件整体从源分支取出（`git show <ref>:<path>`），只改 import 和 loader 调用，
   不要边移植边重排格式。
3. 编译，让编译器列出 API 差异，再把差异补进 `IMinecraftVersionHelper` 和对应实现。
4. 跑 `publishMods -Ppublish_debug=true` 确认两个平台的元数据都对。
