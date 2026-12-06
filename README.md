[![CurseForge Downloads](https://img.shields.io/curseforge/dt/625069?style=for-the-badge&logo=curseforge&label=CurseForge&color=f16436)](https://www.curseforge.com/minecraft/mc-mods/async-locator)
[![Modrinth Downloads](https://img.shields.io/modrinth/dt/rkN8aqci?style=for-the-badge&logo=modrinth&label=Modrinth&color=5da426)](https://modrinth.com/mod/async-locator)
[![Static Badge](https://img.shields.io/badge/Licence-MIT-white?style=for-the-badge&link=https%3A%2F%2Fchoosealicense.com%2Flicenses%2Fmit%2F)](https://choosealicense.com/licenses/mit/)

![Versions](https://cf.way2muchnoise.eu/versions/MC%20Versions_625069_all(555555-007ec6-ffffff-ffffff).svg?badge_style=for_the_badge)

# AsyncLocator
Changes the searching of features to be asynchronous to mitigate associated lag

Exploration maps generated in Lootr inventories are updated in their per-player
container, including if the chest is closed while the search is running.
Maps already stuck on "Working..." from an earlier version cannot be recovered
automatically; the fix applies to newly generated maps.

## Building

Run the Gradle wrapper with Java 21 and both Java 17 and 21 toolchains installed:

```shell
./gradlew build
```

This builds separate Fabric artifacts for Minecraft 1.20 through 1.20.6, and
Forge artifacts for those versions except 1.20.5, for which Forge was not
published. The artifacts are in `Fabric/build/libs` and `Forge/build/libs`.

To build a single target, specify its version and loader tasks:

```shell
./gradlew :Fabric:build :Forge:build -PtargetMinecraft=1.20.6
./gradlew :Fabric:build -PtargetMinecraft=1.20.5
```

The Forge 1.20.6 development server currently fails to start because of a
duplicate-module error; its packaged artifact has not been runtime-verified.
