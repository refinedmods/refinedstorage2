# Unofficial NeoForge port for Minecraft 26.3

This branch contains a community-maintained port of the NeoForge target of Refined Storage to Minecraft 26.3. It is not an official Refined Mods release and is shared for developer review and early testing.

## Target environment

- Minecraft: `26.3`
- NeoForge: `26.3.0.103`
- Java: JDK `25`
- Gradle wrapper: `9.5.0`
- Refined Architect: `1.8.0` with the matching Minecraft 26.3 migration

## Scope

- NeoForge target only.
- Migrates client UI/input, rendering, storage and crafting API call sites affected by 26.3.
- Updates the `recipe_unlocked` advancement predicate to the 26.3 `recipes` field and regenerates the corresponding common datapack resources.
- Updates the NeoForge minimum version metadata to `26.3.0.103`.

The Fabric target is not ported in this branch. Do not use the root `build` task as a validation command for this NeoForge-only contribution; the Fabric module still has unresolved 26.3 API changes.

## Build and validation

The following task completed successfully on Windows with JDK 25, using the matching Refined Architect 26.3 / `1.8.0` port published to the local Maven repository:

```powershell
.\gradlew.bat :refinedstorage-neoforge:build --rerun-tasks --no-daemon --max-workers=4 --console=plain
```

The NeoForge module compiled, packaged its JAR, and passed its module Checkstyle tasks. The module's test task was skipped by the current project configuration; this does not constitute a full gameplay or dedicated-server regression test.

A normal checkout cannot resolve the Refined Architect `1.8.0` dependency until the matching 26.3 Refined Architect build is published or built locally. The companion migration is therefore a prerequisite for reproducing this build.

## Remaining validation

- In-game functionality and recipe/advancement progression across a fresh world.
- Dedicated-server and multiplayer behavior.
- Compatibility with common addons and other mods.
- Full integration of the companion Refined Architect 26.3 release.

This is an unofficial port. It is not a CurseForge release and should not be presented as an official Refined Storage build.
