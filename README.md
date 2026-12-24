# SRE Extra Roles - Source Code

This repository contains the Java source code for three StarRailExpress addons:

- `crimson-count`: 深红伯爵（Crimson Count）与吸血鬼猎人（Vampire Hunter）
- `red-priest`: 红祭司（Red Priest）
- `cowboy-roulette-devil`: 西部牛仔（Cowboy）与轮盘恶魔（Roulette Devil）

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
- `crimson-count` and `red-priest` are the two original projects for which the Java source was available.
- `cowboy-roulette-devil` is the third project, newly added here by porting the 西部牛仔 and 轮盘恶魔 content from RicordRailExpress.
- 大运司机, 倒霉蛋 and 恶魔契约者 were not included because only decompiled code was available for those roles.
