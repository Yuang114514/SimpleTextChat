# 多版本分支速查

通用做法见 skill `minecraft-multiversion`（`.dsh/skills/minecraft-multiversion/SKILL.md`）。
本文件只记本仓库的**实例**，不作为规则说明。

## 分支与工具链

| 分支 | loader | Gradle | 运行 Gradle 的 JVM |
|---|---|---|---|
| `fabric/1.20.1-1.20.4` | Fabric | 9.x | 25 |
| `fabric/1.20.5-1.21.11` | Fabric | 9.x | 25 |
| `fabric/26.1+` | Fabric | 9.x | 25 |
| `forge/1.20.1` | Forge | 8.8 | 17 / 21 |

模组字节码统一 Java 17。

## 例子：`fabric/1.20.5-1.21.11`

`include 'common', '1.20.5', '1.21', '1.21.5', '1.21.6', '1.21.9', '1.21.11'`，
每个子项目在自己的 `gradle.properties` 里声明兼容列表：

| 子项目 | 覆盖的 MC 版本 |
|---|---|
| 1.20.5 | 1.20.5, 1.20.6 |
| 1.21 | 1.21 – 1.21.4 |
| 1.21.5 | 1.21.5 |
| 1.21.6 | 1.21.6 |
| 1.21.9 | 1.21.9, 1.21.10 |
| 1.21.11 | 1.21.9, 1.21.10, 1.21.11 |

11 个游戏版本由 6 个子项目覆盖：只有 API 真的变了才加项目，其余只改兼容列表。

## 命令

```powershell
# Fabric 分支
$env:JAVA_HOME="C:\Program Files\Javas\JDK25"; .\gradlew.bat build

# Forge 分支
$env:JAVA_HOME="C:\Program Files\Javas\OpenJDK21"; .\gradlew.bat build

# 发布（先干跑，只打印元数据）
.\gradlew.bat publishMods -Ppublish_debug=true -Pchangelog="..."
.\gradlew.bat publishMods -Pchangelog="..."
```

发布用的产物：Fabric 为 `build/libs/<name>-fabric-<版本>.jar`，Forge 为 `text_chat-<版本>-all.jar`（jarJar）。
