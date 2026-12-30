# Local build inputs

Keep the Maven directory structure and the original filenames. Gradle uses
these inputs during compilation and remapping. Do not copy this directory
into a game instance.

## Forge build tools

| Component | Version | Upstream |
| --- | --- | --- |
| MergeTool | 1.1.5 (Forge API and regular), 1.1.7 (NeoForm API, regular and fat JAR) | [MergeTool](https://github.com/MinecraftForge/MergeTool) |
| InstallerTools (fat JAR) | 1.2.0 and 1.3.2 | [InstallerTools](https://github.com/MinecraftForge/InstallerTools) |
| ForgeAutoRenamingTool (all JAR) | 1.0.2 | [ForgeAutoRenamingTool](https://github.com/MinecraftForge/ForgeAutoRenamingTool) |
| ForgeFlower (Apache 2.0) | 2.0.629.0 | [ForgeFlower](https://github.com/MinecraftForge/ForgeFlower) |
| DiffPatch (all JAR, MIT license inside) | 2.0.0.36 | [DiffPatch](https://github.com/TheCBProject/DiffPatch) |
| JavaSourceTransformer CLI bundle (LGPL 2.1) | 1.0.74 | [JST](https://github.com/NeoForged/JavaSourceTransformer) |
| MCPConfig | 1.20.1 and 1.20.1-20230612.114412 | [MCPConfig](https://github.com/MinecraftForge/MCPConfig) |
| Annotations | 24.0.1 | [JetBrains](https://github.com/JetBrains/java-annotations) |
| Mixin and its annotation processor | 0.8.5 | [SpongePowered](https://github.com/SpongePowered/Mixin) |

MergeTool, InstallerTools and ForgeAutoRenamingTool are available from [Forge Maven](https://maven.minecraftforge.net/net/minecraftforge/)
under the [LGPL 2.1](LICENSE-LGPL-2.1). The table links to their source projects.
Some local POMs are minimal descriptors for the selected artifacts.
Both InstallerTools versions must remain separate in NeoFormRuntime's manifest.

MCPConfig data is credited to Forge Development LLC. The [upstream notice](LICENSE-MCPConfig)
is reproduced from the [project license](https://github.com/MinecraftForge/MCPConfig/blob/master/LICENSE).
The two unmodified ZIPs have identical SHA-256
`f46d1050d8bed9046886b90a0d2fb80b4c6b5120fc35d32e5d37498dbe0a6d2a`.
The Mixin JARs include their own license. JetBrains annotations use the
[Apache License 2.0](LICENSE-Apache-2.0).

## Mod dependencies

`maven/dev/simulated/deps/` supplies Create, Flywheel, Registrate, Ponder,
Veil and Sable. Keep `MixinExtras-0.5.3.jar` at the top level.
The Sable 2.0.6 dependency was built from the
[Sable-DC 64c1a8e source](https://github.com/SHZSZHS/sable-DC/tree/64c1a8ef615734c79ea1f1cb05f83f2924e2a148)
with the build-only MergeTool resolution fix. It includes the plot random tick fix.
Its SHA-256 is `14d311c0146a8de3c2572b33afeefbd33b752ea703815958621ef0aa822e7dc8`.
See the [Sable license](LICENSE-Sable.md) and notices in the JAR.
The bundle contains only the three Simulated Project modules. Players must
install Sable separately.

## Forge 47.4.0 support libraries

The local Maven layout also includes [FML and language providers](https://github.com/MinecraftForge/MinecraftForge),
[JarJar](https://github.com/MinecraftForge/JarJar) 0.3.19 and
[SrgUtils](https://github.com/MinecraftForge/SrgUtils) 0.4.11.
See [LGPL 2.1](LICENSE-LGPL-2.1) and their respective Maven metadata.
[ModLauncher](https://github.com/McModLauncher/modlauncher) 10.0.9 and
[BootstrapLauncher](https://github.com/McModLauncher/bootstraplauncher) 1.1.2
are by cpw. See [launcher license notices](launcher-licenses/).
These are build inputs. Install Forge from its official distribution.
