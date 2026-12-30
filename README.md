## The Simulated Project for 1.20.1 Forge

This repository contains an unofficial 1.20.1 Forge adaptation of
[The Simulated Project](https://github.com/Creators-of-Aeronautics/Simulated-Project).

This port not affiliated with or endorsed by the upstream team.

This port has only been partially tested in [DeceasedCraft](https://www.curseforge.com/minecraft/modpacks/deceasedcraft) under 1.20.1 Forge 47.4.10; other modpacks are untested. The game may crash at any time or corrupt saved worlds, so use it with caution and back up your worlds.

## Original assets (player-provided)

The upstream textures, models, sounds, and language files are All Rights Reserved and are
**not bundled with this port**. Supply them from the official Create Aeronautics 1.21.1 JAR:

1. Download the official JAR from
   [CurseForge](https://www.curseforge.com/minecraft/mc-mods/create-aeronautics).
2. Put that JAR (or an official resource-pack ZIP) into the instance's `resourcepacks/`
   folder, **not** `mods/`.
3. Restart the game. On a client the port scans archives in `resourcepacks/`, extracts only
   their `assets/aeronautics/`, `assets/simulated/`, and `assets/offroad/` entries into
   `<game directory>/.cache/aeronautics/pack`, and mounts them as the top, always-on built-in
   resource pack `simulated:official_assets`.

No files are downloaded by the mod, and no code from the supplied archive is loaded. The
source archive is only read; keep it in `resourcepacks/`. Nested JARs under
`META-INF/jars/` and `META-INF/jarjar/` are checked for the same assets.

The official 1.21.1 models identify their OBJ loader as `neoforge:obj`. Only in the
extracted cache, the port rewrites that loader id to the equivalent 1.20.1 Forge id
`forge:obj`, which lets the steering wheel, mecanum/plunger wheels, and offroad tires load.

If the assets are still missing when the title screen appears, the client shows a notice
with shortcuts to the official page and the `resourcepacks/` folder. The pack is registered
during client startup, so restart after adding or replacing the archive. Its cache is keyed
by archive path, size, and modification time; delete `<game directory>/.cache/aeronautics` to force
a clean rebuild. Data files, recipes, and registries remain in the mod as usual; only
client resources are player-provided.

The only asset files added by this port are the notice screen's own English and Simplified
Chinese UI strings in `assets/aeronautics_reforged/lang/`. They contain no upstream assets and
are deliberately outside the namespaces scanned for the official archive. When Minecraft is set
to Simplified Chinese, the notice screen is displayed in Chinese; other languages use English.

## Bundled build (single mod JAR)

The `bundle` subproject packages the three production mod JARs and their Forge Jar-in-Jar
metadata into one distributable JAR. It embeds the JARs unchanged (their manifests, mixins,
access transformers and resources stay intact). Do not install the three individual mod JARs
alongside the bundle; that would register duplicate mod IDs.

The outer JAR is a metadata-only `lowcodefml` mod, because Forge 1.20.1 otherwise requires an
`@Mod` class for a `javafml` container. Its `META-INF/mods.toml` declares only the wrapper,
while `META-INF/jarjar/metadata.json` tells Forge's Jar-in-Jar loader which three nested JARs
to add as normal mods. A root `pack.mcmeta` is also included: Forge scans every mod JAR as a
resource pack, and without this file it shows a "valid ResourcePackInfo" loading warning.

Extract the complete GitHub source ZIP or clone the repository.
Use JDK 17 for the mod. NeoFormRuntime also needs a JDK 21 toolchain.
Gradle can provision it via Foojay. If that service is unavailable, install
both JDKs locally and point `JAVA_HOME` at JDK 17.
Run the following command from the project root in Windows PowerShell.

```powershell
.\build.cmd
```

This runs `:bundle:jar` with the Gradle 9.4.1 wrapper. The Windows script
tries regional mirrors before the official Gradle distribution. Every source
uses the same pinned SHA-256. Gradle build errors are returned directly.

The standard wrapper also works with `.\gradlew.bat :bundle:jar` on Windows
or the following command on Linux and macOS.

```text
./gradlew :bundle:jar
```

Keep [libs](libs/README.md) intact. A separate Sable checkout, a custom Gradle
init script and a pre-existing cache are unnecessary. The first build still
requires internet access for Gradle, plugins, Minecraft, Forge and other Maven
artifacts. Set `GRADLE_USER_HOME` before building to choose a cache directory.

The result is `bundle/build/libs/create-aeronautics-bundled-forge-1.20.1-1.3.3.jar`. Install
that single JAR in `mods/` instead of the three individual mod JARs. Other dependencies
(Create, Sable, Veil, Flywheel and so on) remain separate, and the player-provided official
assets still belong in `resourcepacks/` as described above.

Requirements: 

- Minecraft 1.20.1
- Forge 47.4.0
- Create 6.0.8
- Flywheel 1.0.5
- Veil 1.0.0.296
- [Sable-DC](https://github.com/SHZSZHS/sable-DC) 2.0.6
- Java 17

The download links below are for the upstream 1.21.1 release, not this port.

## Upstream README

![banner](./images/banner.png)

<div>
    <h1 align="center" style="display: block; margin-bottom: 10px;">The Simulated Project
        <div>
            <a href="https://discord.gg/createaeronautics">
                <img alt="Discord" src="https://img.shields.io/discord/937435293294919690?logo=Discord&logoColor=1C1C1C&label=%20&labelColor=5865F2&color=2C2C2C">
            </a>
            <a href="https://modrinth.com/project/create-aeronautics">
                <img src="https://img.shields.io/modrinth/dt/create-aeronautics?logo=modrinth&amp;label=&amp;suffix=%20&amp;style=flat&amp;color=242629&amp;labelColor=5CA424&amp;logoColor=1C1C1C" alt="Modrinth Download"/>
            </a>
            <a href="https://www.curseforge.com/minecraft/mc-mods/create-aeronautics">
                <img src="https://img.shields.io/curseforge/dt/676721?logo=curseforge&amp;label=&amp;suffix=%20&amp;style=flat&amp;color=242629&amp;labelColor=F16436&amp;logoColor=1C1C1C" alt="CurseForge Download"/>
            </a>
        </div>
    </h1>
    <p>
        A suite of mods extending Create with physics-based contraptions. Our aim with these mods is to provide a cohesive and seamless way to interact with physics objects in Minecraft. Planes, cars, and weird insect machines are all made fully possible using Create Simulated!
        
Crowdin: https://crowdin.com/project/create-aeronautics
    </p>
    <h1></h1>
    <div>
        <img src="./images/simulated_banner.png">
        <div align="center">
            <p>
                Simulated is the core of the project. It provides assembly, redstone components, and all tools necessary for interacting with simulated contraptions.
            </p>
        </div>
        <h1></h1>
        <img src="./images/aeronautics_banner.png">
        <div align="center">
            <p>
                Aeronautics enables all manner of flying contraptions with hot air, propellers, and magic floating rocks.
            </p>
        </div>
        <h1></h1>
        <img src="./images/offroad_banner.png">
        <div align="center">
            <p>
                Offroad allows you to put almost anything that looks like a wheel to use in making land vehicles.
            </p>
        </div>
        <h1></h1>
    </div>
    <div align="center">
        <a href="https://github.com/ryanhcode/sable">
            <img alt="powered by sable" src="./images/sable_512h.png" width="250">
        </a>
    </div>
</div>
