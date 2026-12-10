# Universal API

[Universal API]() is a library for building multiplatform minecraft mods.

## Usage

Build a mod with the [Universal Gradle Plugin](https://github.com/huskuraft/universal-gradle-plugin), from the
Huskuraft repository (`https://repo.huskuraft.dev/releases`, in both `pluginManagement` and the dependency
repositories):

```groovy
plugins {
    id 'dev.huskuraft.universal' version '0.8.0'
}

dependencies {
    implementation 'dev.huskuraft.universal:common-api:0.4.0'
}
```

That builds one jar for each Minecraft version below, holding every loader marked for it. To build fewer:

```groovy
universal {
    minecraft from: '1.20.1', to: '1.21.1'
    loaders 'fabric', 'neoforge'
}
```

## Targets

| Minecraft <br/>`version` | Minecraft Compatibility    | Fabric <br/> `fabric-api` | Quilt <br/> `quilt-api` | Forge <br/> `forge-api` | NeoForge <br/> `neoforge-api` |
|--------------------------|----------------------------|:-------------------------:|:-----------------------:|:-----------------------:|:-----------------------------:|
| `26.4`                   | `26.4`                     |          &check;          |         &check;         |                         |            &check;            |
| `26.3`                   | `26.3`                     |          &check;          |         &check;         |                         |            &check;            |
| `26.2`                   | `26.2`                     |          &check;          |         &check;         |                         |            &check;            |
| `26.1.2`                 | `26.1.2` `26.1.1` `26.1`   |          &check;          |         &check;         |                         |            &check;            |
| `1.21.11`                | `1.21.11`                  |          &check;          |         &check;         |                         |            &check;            |
| `1.21.10`                | `1.21.10`                  |          &check;          |         &check;         |                         |            &check;            |
| `1.21.9`                 | `1.21.9`                   |          &check;          |         &check;         |                         |            &check;            |
| `1.21.8`                 | `1.21.8` `1.21.7` `1.21.6` |          &check;          |         &check;         |                         |           &check;¹            |
| `1.21.5`                 | `1.21.5`                   |          &check;          |         &check;         |                         |            &check;            |
| `1.21.4`                 | `1.21.4`                   |          &check;          |         &check;         |                         |            &check;            |
| `1.21.3`                 | `1.21.3` `1.21.2`          |          &check;          |         &check;         |                         |            &check;            |
| `1.21.1`                 | `1.21.1` `1.21`            |          &check;          |         &check;         |         &check;         |            &check;            |
| `1.20.6`                 | `1.20.6` `1.20.5`          |          &check;          |         &check;         |         &check;         |            &check;            |
| `1.20.4`                 | `1.20.4` `1.20.3`          |          &check;          |         &check;         |         &check;         |                               |
| `1.20.2`                 | `1.20.2`                   |          &check;          |         &check;         |         &check;         |                               |
| `1.20.1`                 | `1.20.1` `1.20`            |          &check;          |         &check;         |         &check;         |                               |
| `1.19.4`                 | `1.19.4`                   |          &check;          |         &check;         |         &check;         |                               |
| `1.19.3`                 | `1.19.3`                   |          &check;          |         &check;         |         &check;         |                               |
| `1.19.2`                 | `1.19.2` `1.19.1` `1.19`   |          &check;          |         &check;         |         &check;         |                               |
| `1.18.2`                 | `1.18.2`                   |          &check;          |         &check;         |         &check;         |                               |
| `1.18.1`                 | `1.18.1` `1.18`            |          &check;          |         &check;         |         &check;         |                               |
| `1.17.1`                 | `1.17.1`                   |          &check;          |         &check;         |         &check;         |                               |

¹ NeoForge only from `1.21.7`: it never released a stable build for `1.21.6`.

### Plugins

Add an integration as a dependency, at the same version as `common-api`. Every jar then carries it, and it stays
inactive when the integrated mod is not installed.

| Name                                                                                                                                                                    | Artifact                | Note                                                   |
|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------|--------------------------------------------------------|
| [Open Parties and Claims](https://modrinth.com/mod/open-parties-and-claims)                                                                                             | `open-pac-plugin-api`   | Allows you to claim chunks and add build permissions.  |
| [FTB Chunks Fabric](https://www.curseforge.com/minecraft/mc-mods/ftb-chunks-fabric) / [FTB Chunks Forge](https://www.curseforge.com/minecraft/mc-mods/ftb-chunks-forge) | `ftb-chunks-plugin-api` | Allows you to claim chunks and add build permissions.  |
| [ViaFabric](https://github.com/ViaVersion/ViaFabric) / [ViaForge](https://github.com/ViaVersion/ViaForge)                                                               |                         | Allows you to connect to a different Minecraft version |

```groovy
dependencies {
    implementation 'dev.huskuraft.universal:open-pac-plugin-api:0.4.0'
    implementation 'dev.huskuraft.universal:ftb-chunks-plugin-api:0.4.0'
}
```

## License

Universal API is licensed under LGPLv3.
