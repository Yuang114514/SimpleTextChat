---
name: minecraft-multiversion
description: "Organize one Minecraft mod across several Minecraft versions and loaders as a common core plus per-version subprojects, abstract only the APIs that really changed, keep the Gradle-JVM/toolchain matrix straight, and publish the resulting jars to Modrinth and CurseForge."
whenToUse: "When a Minecraft mod must support several game versions or both Fabric and Forge; when adding a new MC version, splitting an existing single-version repo, porting feature commits between branches, wiring Modrinth/CurseForge publishing, or debugging version-specific compile failures and jar/publish mistakes."
metadata:
  version: "1.0.0"
  author: "lead"
  verified_on: "SimpleTextChat, 1.20.1 Forge + 1.20.1..26.x Fabric, 2026-11"
---

# Minecraft mod: common core + version subprojects

## Shape of the repo

```
common/            loader independent code (config, core, api, screens)
1.20.1/ 1.20.2/    one subproject per version *range* that needs its own code
settings.gradle    include 'common', '1.20.1', '1.20.2', ...
```

Two valid wiring styles; pick by loader:

- **Fabric / Loom**: real multi-project. Each version project applies Loom, depends on `project(':common')`, and may use `loom.splitEnvironmentSourceSets()` so client-only code lives in `src/client/java`.
- **Forge / ForgeGradle 6**: keep one Gradle project and merge source dirs —
  `sourceSets.main.java.srcDirs = ['common/src/main/java', '1.20.1/src/main/java']`,
  resources from the version dir only (`1.20.1/src/main/resources`). ForgeGradle reobf/jarJar then keep working; a true multi-project with `reobf` is fragile.

Directory split rule: put anything that compiles against loader APIs or Minecraft APIs used identically everywhere in `common`; put the `@Mod`/entrypoint, event wiring, keybinding registration, config-spec integration, resources and `META-INF`/`fabric.mod.json` in the version project.

## Version abstraction — the one rule that scales

Do not branch on version numbers. Add one narrow interface and implement it per version:

```java
public interface IMinecraftVersionHelper {
    void setScreen(Screen screen);
    KeyMapping getFeatureToggleKey();
    void openUri(String uri);
    HoverEvent getShowTextEvent(Component text);
    <T> CycleButton.Builder<T> cycleButtonBuilder(Function<T, Component> onChange, T initial);
    LinearLayout createVerticalLayout(int w, int h);
    LayoutSettings defaultLayoutSettings(LinearLayout layout);
}
```

- `MinecraftVersionHelper.HELPER` is set once at client init by the version project (`new Minecraft1_20_1VersionHelper()`).
- `common` code calls only `MinecraftVersionHelper.HELPER.*`; it never imports a version-specific class.
- Extend the interface when an API breaks; never fork a whole screen for one version.
- Keep the interface API-shaped (what changed), not feature-shaped (what the mod does).

## Branch and version strategy

- Branch name = loader + covered range: `fabric/1.20.1-1.20.4`, `forge/1.20.1`, `fabric/1.20.5-1.21.11`.
- A subproject publishes every game version its helper is binary compatible with, e.g. the 1.20.2 project also lists 1.20.3.
- New MC version: first try adding it to an existing subproject's publish list; only add a subproject when compilation actually breaks.
- Porting features between branches: the release-version "pump" commits usually only bump other subprojects' `gradle.properties`, so cherry-picking them is a no-op. Port by feature: copy the final file from the source branch and adapt imports/loader calls, never reformat whole files.

## Real breakpoints worth remembering

- **1.20.2 layout rename**: `LinearLayout(w, h, Orientation)` → `LinearLayout.vertical()/horizontal()`; `defaultChildLayoutSetting()` → `defaultCellSetting()`, `newChildLayoutSettings()` → `newCellSettings()`.
- **`SpacerElement`** only exists from ~1.20.5; earlier versions need a tiny local spacer widget.
- **ModMenu 9.2.0** pulls `eu.pb4:placeholder-api`, which is not in the default repositories → pin an older version (9.0.0 for 1.20.4) or add the repo.

## Toolchain matrix (most build failures live here)

| Stack | Gradle | JVM that runs Gradle | Mod bytecode |
|---|---|---|---|
| Fabric Loom 1.19 + CurseForgeGradle 1.3.33 | 9.x | 25 | Java 17 |
| ForgeGradle 6.0 | 8.8 | 17 or 21 (not 25) | Java 17 |

- Toolchain ≠ Gradle JVM. Keep `java.toolchain.languageVersion = 17` and `options.release = 17`, but launch Gradle with the JVM from the table (`$env:JAVA_HOME=...\OpenJDK21`).
- CurseForgeGradle 1.3.x is compiled for Java 25 (class major 69) and cannot load on 21; 1.1.x still runs but its legacy endpoints return 403.
- CI must match: `actions/setup-java` with the same major version.

## Publishing

- **Modrinth** — Minotaur 2.10.0, one task per subproject: `loaders = ['fabric'|'forge']`, `gameVersions` from a per-subproject `publish_game_versions`, `debugMode = true` for dry runs.
- **CurseForge** — use the legacy upload API directly:
  - `POST https://legacy.curseforge.com/api/projects/{projectId}/upload-file`
  - header `X-Api-Token: <token>`; multipart fields `metadata` (JSON string) and `file`
  - metadata keys: `changelog`, `changelogType` (`markdown`), `displayName`, `releaseType`, `relations`, and **`gameVersionNames: ["1.20.1","Forge","Java 17","Client"]`**
  - `gameVersions` is the integer-id variant; sending names there fails with `Expected Integer but got String` (errorCode 1002)
  - `api.curseforge.com/v1/projects/{id}/uploadFile` **does not exist** (404). The browser's `authors.curseforge.com/.../upload-file-chunk` is a session-authenticated web uploader, not a public API — chunking is not required for ~30 MB jars.
  - Send the body with a fixed content length, not chunked transfer encoding.
- Serialize uploads (`mustRunAfter` chain); several 25 MB jars in parallel trip socket timeouts.
- Secret lookup order: `secrets.json` → environment → `-P` property; keep `secrets.json` in `.gitignore`.
- The upload file is the jarJar output `*-all.jar`, not the thin `*.jar`.

## Checklist before saying "built and published"

1. `./gradlew build` green for every subproject.
2. Inspect the jar: classes from `common` + version dir, `META-INF/jarjar/*` nested libs, licenses, and a fully expanded `mods.toml` / `fabric.mod.json` (no `${...}` left).
3. `publishMods -Ppublish_debug=true` prints the exact metadata for both platforms.
4. Clear stale jars from `build/libs` first — a branch switch leaves the other loader's jars there and they get picked up by upload tasks.
5. Runtime smoke test is separate from compilation: a clean compile only proves the signatures exist.

## Known pitfalls

- Java version creep (`List.getFirst()`, pattern switch, record patterns) is caught by compiling with `--release 17`.
- Keep loader descriptors out of the wrong branch (`fabric.mod.json` inside a Forge resource dir).
- Cloudflare may challenge non-browser clients on `legacy.curseforge.com`; Java's HttpClient often passes where PowerShell/.NET gets `Cf-Mitigated: challenge`. If challenged, upload from another network or manually.
- Do not assume a CurseForge token is valid because a read endpoint answered — validate with a metadata-only POST, which returns `Missing field 'file'` (errorCode 1003) once auth and schema both pass.
