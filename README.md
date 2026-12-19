# SRE Extra Roles - Source Code

This repository contains the Java source code for two StarRailExpress addons:

- `crimson-count`: 深红伯爵（Crimson Count）与吸血鬼猎人（Vampire Hunter）
- `red-priest`: 红祭司（Red Priest）

## Build

Each project is a Fabric 1.21.1 Gradle project using Fabric Loom. The following compile-only dependencies are not included in this repository:

- `libs/star_rail_express-4.5.0-dev.jar`
- `libs/wathe-1.3.2.jar`

Place those files into each project's `libs/` folder, then run the Gradle wrapper:

```powershell
.\gradlew.bat build
```

These libraries are required for compilation only. The corresponding mods provide them at runtime.

## Notes

- No build outputs, Gradle caches, or third-party jars are included.
- `crimson-count` and `red-priest` are the two projects for which the original Java source was available.
- 大运司机, 倒霉蛋 and 恶魔契约者 were not included because only decompiled code was available for those roles.
