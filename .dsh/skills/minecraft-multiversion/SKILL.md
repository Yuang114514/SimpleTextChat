---
name: minecraft-multiversion
description: "Structure one Minecraft mod across many game versions and loaders as a thin common core plus per-version projects, push every version-specific API behind one small interface, and keep the Gradle-JVM versus mod-Java split straight when building and publishing."
whenToUse: "When a mod must ship for several Minecraft versions or for both Fabric and Forge; when adding a new MC version, splitting a single-version mod into a common core plus version projects, abstracting version-specific APIs, porting feature work between version branches, or debugging version-dependent build and publishing failures."
metadata:
  version: "2.0.0"
  author: "lead"
  note: "Distilled from a mod that ships 1.20.1 through 26.x on Fabric and Forge."
---

# Multi-version Minecraft mods: common core + per-version projects

## The three layers

1. **Core** — domain logic and UI composition that touches only Minecraft APIs stable across the whole supported range.
2. **Platform seam** — one small interface per capability that actually changed between versions, with one implementation per version project, chosen once at startup.
3. **Loader glue** — entrypoints, event registration, keybindings, config-spec wiring, resources, metadata files.

The invariant: version differences live in layer 2 and 3 only. A new game version should add an *implementation*, never an `if (version == ...)` in core. If you cannot name the seam an API difference belongs to, that difference is not yet understood.

## Choosing the seam

- Abstract a *verb of the game API*, not a feature of the mod: "make a cycle button", "open this URI", "build a vertical layout", "register the HUD".
- Extend the interface when an API is renamed, moved, or re-signatured across versions.
- When a type simply does not exist on some versions, prefer a self-contained shim widget in core over an interface method — the seam is for calls, shims are for missing types.
- Leave stable APIs alone. `Component`, `Screen`, `GuiGraphics`, `EditBox`, `CycleButton` usually compile unchanged across a loader's range; abstracting them is pure cost.
- Keep the seam additive: existing implementations keep compiling when a method is added for a newer version.

## Wiring the build

Two shapes; pick the one your build plugin tolerates:

- **Project per version** (Fabric/Loom): `settings.gradle` includes `common` and each version project; every version project applies the loader plugin, depends on `project(':common')`, and carries its own resources and metadata (`fabric.mod.json`). Client-only code can live in a split source set.
- **Single project, merged sources** (Forge/ForgeGradle): one Gradle project whose `sourceSets.main.java.srcDirs` lists the common dir plus the version dir, with resources taken only from the version dir. Reobfuscation and jar-in-jar keep working; a true multi-module Forge build is where toolchains start fighting back.

Either way the version project owns: loader entrypoint, event handlers, resource files, loader descriptor, and the seam implementation.

## Version ranges and branches

- A branch covers a *range* that shares one seam, e.g. `fabric/1.20.5-1.21.11`. Branch names encode loader plus range; that is how a reader knows which subprojects to expect.
- One project per minor release whose API breaks. Each project declares the **list** of game versions it is compatible with, not only its own build version — that list is what publishing consumes.
- Adding a game version: try the existing project first, bumping only its compatibility list. Create a project when the compiler says the API moved.
- Leave unused versions out of the branch; delete dead helpers instead of keeping compatibility branches.

### Worked example — `fabric/1.20.5-1.21.11`

```text
settings.gradle → common, 1.20.5, 1.21, 1.21.5, 1.21.6, 1.21.9, 1.21.11

1.20.5  → 1.20.5, 1.20.6
1.21    → 1.21, 1.21.1, 1.21.2, 1.21.3, 1.21.4
1.21.5  → 1.21.5
1.21.9  → 1.21.9, 1.21.10
1.21.11 → 1.21.9, 1.21.10, 1.21.11
```

Eleven game versions covered by five projects: each carries its own `minecraft_version`, matching loader/API dependency versions, and the compatibility list above. A project exists only where the API actually moved; the overlap at 1.21.9–1.21.11 is intentional (two lines converge on the same API).

## Toolchain matrix

The mod's bytecode target and the JVM that runs Gradle are independent decisions:

| Build plugin | Gradle | JVM that runs Gradle | Mod bytecode |
|---|---|---|---|
| Fabric Loom 1.19 | 9.x | 25 | lowest supported (often 17) |
| ForgeGradle 6 | 8.8 | 17 or 21 (not 25) | 17 |

- Pin the mod target with a toolchain plus `options.release`, so the Gradle JVM can be newer than the mod.
- The publishing plugin can force the Gradle JVM: some CurseForge plugins only load on Java 25. If that conflicts with the loader plugin, bypass the plugin (see publishing) instead of upgrading Gradle.
- CI must install the JVM from the Gradle column, not the mod's target.

## Abstracting an API change — recipe

1. Bump the version project's minecraft version and build; collect compile errors.
2. Group them: same call renamed/re-signatured → one seam method; type missing entirely → a shim in core.
3. Implement the seam method in that version's helper, leaving other helpers untouched.
4. Touch core only where the *shape* of the call changed, not where only the signature did.
5. Rebuild every project; a seam that does not compile for old versions is wrong.

## Publishing many jars

- **Modrinth (Minotaur)**: one publish task per version project; loader list plus the project's compatibility versions. Use debug mode to print metadata without uploading.
- **CurseForge**: the public upload route is `POST https://legacy.curseforge.com/api/projects/{projectId}/upload-file`, multipart with a `metadata` JSON string and the `file`, authenticated by `X-Api-Token`.
  - Metadata: `changelog`, `changelogType` (`markdown`), `displayName`, `releaseType`, `relations`, and `gameVersionNames` as an array of names such as `["1.20.1","Forge","Java 17","Client"]`.
  - The integer variant is `gameVersions`; passing names there fails validation.
  - There is no `api.curseforge.com/v1/.../uploadFile` route (404), and the browser's `authors.curseforge.com/.../upload-file-chunk` is a session-authenticated web uploader — chunking is not needed for tens of megabytes.
  - Send a fixed content length, not chunked transfer encoding.
  - Serialize uploads across projects; several dozen-megabyte bodies in parallel hit socket timeouts.
- Upload the fat / jar-in-jar artifact users install, not the thin class jar.
- Tokens: ignored file first, environment and Gradle properties as fallback. A token is not proven valid by a read endpoint answering — probe with metadata-only upload and expect a "missing file" error.

## Pre-flight checklist

1. Every version project builds.
2. Each jar contains the core classes, the loader descriptor, and a fully expanded metadata file (no unresolved placeholders).
3. Compatibility lists match reality; nothing claims a version it does not run on.
4. Publishing dry run prints correct metadata for every project before the first real upload.
5. Stale artifacts from another branch are cleared out of the output directory first.

## Pitfalls

- Java creep: newer language features (`List.getFirst()`, pattern switches, record patterns) only surface when compiling with an explicit release target.
- Wrong loader descriptor in the wrong branch's resource directory.
- Assuming a version range is compatible because it compiles — a range means "same API", which must be checked per seam method.
- Treating a build that compiles as a build that runs: a compile proves signatures, not behaviour.
