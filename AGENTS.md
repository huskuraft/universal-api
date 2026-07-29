# AGENTS.md

## Overview
Universal API (`dev.huskuraft.universal`) is a Java library that lets a single Minecraft
mod codebase target **Fabric, Quilt, Forge, and NeoForge** across many Minecraft versions
(1.17.1 through 1.21.6+) through one shared set of interfaces. It is built and maintained by
Huskuraft and is the foundation of the `effortless` mod. License: LGPLv3.

## Repository layout
- `common-api/` — pure, loader- and Minecraft-agnostic interfaces
  (`dev.huskuraft.universal.api.*`): core game model, events, gui, networking, rendering,
  math, tags, sound, plugin hooks. **Never** let Minecraft or loader-specific classes leak in
  here.
- `plugin-api/<integration>/` — one published module per optional third-party integration,
  holding the loader- and version-agnostic `dev.huskuraft.universal.api.plugin.*` interfaces
  (`ftb-chunks` → `dev.huskuraft.universal:ftb-chunks-plugin-api`, `open-pac` likewise). Kept out
  of `common-api` so it stays generic, and out of `third-party/` because these are *our*
  interfaces and must be publishable. They depend on `common-api` only — never on the stubs.
- `plugin-impl/<integration>-<loader>/vNNNN` — the `@AutoService` implementations bridging a
  `plugin-api` interface to a `third-party` stub, published as e.g.
  `dev.huskuraft.universal:ftb-chunks-fabric-api`. Kept out of the loader modules so those carry no
  third-party integration at all; the dependency runs impl → api, never the reverse.
- `fabric-api/`, `quilt-api/`, `forge-api/`, `neoforge-api/` — one Gradle subproject per
  Minecraft version, named after the Minecraft *data version* (e.g. `v4556` = 1.21.10).
  Each implements `common-api` for that loader + MC version.
- `build-logic/` — included build providing the `dev.huskuraft.universal.library`
  convention plugin plus per-loader plugins (`UniversalFabricPlugin`, `UniversalQuiltPlugin`,
  `UniversalForgePlugin`, `UniversalNeoForgePlugin`) that wire Loom/ForgeGradle/NeoGradle,
  shadow relocation, and publishing.
- `third-party/<integration>/vNNNN` — `compileOnly`-only API stubs for optional integrations
  (FTB Chunks, Open Parties and Claims) so code can compile against them without a hard
  dependency. The stubs mirror Minecraft types in their signatures, so each integration keeps
  one variant per era, in a directory named after the **lowest data version it covers** — the
  same `vNNNN` meaning as the loader modules. Currently
  `ftb-chunks-api/{v0,v3442,v4764}` (`v0` is the old `ftbchunks.data` API, `v3442` the
  `ftbchunks.api` one, `v4764` the 26.1+ `Identifier` rename) and `open-pac-api/{v0,v4764}`.
  See "Third-party stubs" below.
- `patch/`, `gradle/patch/patch.gradle` — internal `createPatch` helper that tries to replay a
  hand-made IntelliJ patch for one MC version across other version directories via string
  substitution. Experimental/fragile porting aid, not a general-purpose tool.
- `effortless/` — **not part of this git repo** (untracked; it's its own git checkout of
  `github.com/huskuraft/effortless`). It's the flagship mod that dogfoods this API, and it is
  **optional**: nothing in this build references it as a Gradle project, so universal-api
  builds fine without the checkout. It is only picked up when `universal.devMods` names it —
  see "Dev mods" below.

## Architecture
- Interfaces live in `common-api` under `dev.huskuraft.universal.api.*`.
- Per-version modules implement them under `dev.huskuraft.universal.vanilla.*` (shared,
  loader-agnostic Minecraft calls), plus loader-specific glue under
  `dev.huskuraft.universal.fabric.*` / `.quilt.*` / `.forge.*` / `.neoforge.*` (events,
  networking, mixins, platform detection).
- Implementations self-register with Google `@AutoService` (e.g.
  `@AutoService(Platform.class)`) instead of hand-written `META-INF/services` files.
- At `shadowJar` time, `dev.huskuraft.universal.vanilla` is relocated to
  `dev.huskuraft.universal.${loader}` (`build-logic/.../UniversalLibraryPlugin.groovy:174`),
  so the same "vanilla" source produces isolated classes per loader.
- At runtime, `PlatformLoader`
  (`common-api/src/main/java/dev/huskuraft/universal/api/platform/PlatformLoader.java`) is a
  bespoke `ServiceLoader`-like resolver: it inspects each service impl's *package name*
  (`.fabric.`, `.quilt.`, `.forge.`, `.neoforge.`, `.vanilla.`) against the *current thread's
  context classloader package* to pick the right implementation (Quilt is allowed to load
  Fabric-marked services too, since Quilt runs Fabric mods).
- Mixins live in `dev.huskuraft.universal.fabric.mixin`, registered **by class name** (not
  wildcard) in `src/main/resources/fabric.mixins.json`, split into a common `mixins` list and
  a `client`-only list.

## Version modules
- Directory name `vNNNN` = Minecraft's data/world version (e.g. `v4556` → 1.21.10). Each
  module's `gradle.properties` sets `minecraft_version` and loader version.
- A version is included only if it passes **two** filters. First, it must be uncommented in the
  matching per-loader array in `settings.gradle` (`settings.gradle:45-146`); the forge array is
  fully commented out (mid-port, ForgeGradle 6 is not Gradle 9 compatible). Directories for
  other versions exist on disk but are dead weight until re-enabled.
- Second, `universal.devVersions` narrows that set further — see "Dev versions" below.
- To add/re-enable a version: uncomment its entry in `settings.gradle`, make sure the `vNNNN`
  directory + `gradle.properties` exist, then build. Verify with `./gradlew projects`, which
  lists exactly what both filters let through.
- `quilt-api/vNNNN` directories currently contain only `gradle.properties` (no `src/`); the
  actual Quilt-flavored implementation (e.g. `QuiltPlatform`) lives inside the matching
  `fabric-api/vNNNN` module, since Quilt can load Fabric's compiled services directly — see
  `PlatformLoader` runtime resolution above.

## common-api's relocated jar
- `ConfigSerializer` and `ConfigFileStorage` expose night-config types in their signatures, and
  `shadowJar` relocates `com.electronwill.nightconfig` → `dev.huskuraft.universal.api.nightconfig`
  (needed because NeoForge ships its own night-config). So **every** consumer must see the
  relocated classes, or its imports won't resolve.
- `common-api/build.gradle:57-69` therefore makes `shadowJar` the artifact of the normal
  `apiElements`/`runtimeElements` variants and **clears their secondary variants**. Without that
  clear, Gradle hands out `build/classes` for compile avoidance on project dependencies — which
  has no relocated night-config — and silently undoes the whole thing.
- Consequence: `project(':common-api')` and the published `dev.huskuraft.universal:common-api`
  mean the same thing. Do not reintroduce a `configuration: 'shadowRuntimeElements'` opt-in;
  that split is what made effortless's `dev.huskuraft.universal.api.nightconfig.*` imports fail.
- night-config is `compileOnly` + `shadow`, never `implementation`: it is bundled relocated, so
  runtime scope would put a second, unrelocated copy on consumers' classpaths.

## Third-party stubs
- Layout is `third-party/<integration>/vNNNN`, discovered from disk by `settings.gradle:149-163`
  — no `include` line to add.
- `UniversalLibraryPlugin.getStubPath` (`:43`) picks the **highest variant not above** the
  consuming module's data version, so `fabric-api/v4556` gets `ftb-chunks-api/v3442` and
  `fabric-api/v4903` gets `ftb-chunks-api/v4764`. The directory name *is* the selector; the two
  cannot drift apart. It throws if no variant covers a module.
- To add an era: copy the newest variant to `vNNNN` (the first data version that needs it) and
  adjust its sources + `gradle.properties` (`minecraft_version`, `java_version`,
  `unobfuscated`). Nothing in `settings.gradle` or `build-logic` changes.
- **Do not retarget a variant in place.** `da6f702` moved `ftb-chunks-api-v1` from 1.17.1 to
  26.2/Java 25 instead of branching it, which orphaned the whole 1.21.x band — every module in
  it failed with *"only compatible with JVM runtime version 25 or newer"*.
- `third-party/build.gradle` configures stubs via `subprojects`, which reaches every descendant,
  so it skips any project without a `plugin_id` property (i.e. the `<integration>` grouping
  projects).

## Plugin integrations
Three layers, so `<loader>-api` stays free of FTB Chunks / Open PAC entirely:

- `plugin-api/<integration>` — the interfaces a consumer calls. Zero Minecraft and zero
  third-party types, so **one artifact covers every loader and MC version**.
- `third-party/<integration>-api/vNNNN` — `compileOnly` upstream stubs, never published.
- `plugin-impl/<integration>-<loader>/vNNNN` — the `@AutoService` bridge. Built with Loom on every
  loader (it only needs Minecraft to type-check stub signatures, and Loom's named mappings are the
  official names Forge/NeoForge compile against), then relocated `vanilla` → `${loader}` so
  `PlatformLoader` still sees a `.fabric.`/`.forge.`/`.neoforge.` marker in the service entry.
  Only Fabric on obfuscated Minecraft gets a `remapJar`.

- **Never reintroduce a `dev.ftb.*` / `xaero.pac.*` import into `<loader>-api`.** The impls must not
  touch `vanilla.core.MinecraftConvertor` either — that is an internal, relocated, per-version class,
  and depending on it is what previously forced one impl copy per Minecraft version. Convert
  coordinates through the plugin-api types instead (`world.getDimensionId().reference()`,
  `blockPosition.x() >> 4`).
- Far fewer variants are needed than there are MC versions: these classes only *name* Minecraft
  types and call no Minecraft method, so intermediary ids and official class names stay valid across
  a whole era. 12 modules cover what used to be 238 duplicated source files.

## Dev-only properties
Two root `gradle.properties` keys tune the build for local development. Both are **committed
empty** — a fresh clone gets the full module set and plain library jars — and both can be
overridden per-invocation with `-P`. Commit them empty and keep your own values as a local,
uncommitted `gradle.properties` change.

### Dev mods (`universal.devMods`)
- Comma-separated paths to sibling mod checkouts, relative to the root project, e.g.
  `universal.devMods=effortless`. Missing paths are silently skipped.
- For each path, `UniversalLibraryPlugin` adds `<path>/src/main/java` as an extra `srcDir` and
  `<path>/src/main/resources` to `processResources` (`UniversalLibraryPlugin.groovy:44,137-147`),
  so the mod is compiled **into** every loader module and `runClient` launches a real mod.
- They are consumed as plain **source directories, not Gradle projects**: no `include` in
  `settings.gradle`, and the mod's own build script is never evaluated. That is deliberate —
  universal-api must never hard-depend on one of its consumers, and the consumer's repo must
  not need edits to be usable here.
- Consequence: dev mod sources compile against the loader module's classpath, which carries
  common-api's **shadowJar** (`configuration: 'shadowRuntimeElements'`,
  `UniversalLibraryPlugin.groovy:90-97`). Night-config is already relocated there, so a dev mod
  must import `dev.huskuraft.universal.api.nightconfig.*`, not `com.electronwill.nightconfig.*`.

### Dev versions (`universal.devVersions`)
- Comma-separated `<loader><dataVersion>` entries with no `v` prefix, e.g.
  `universal.devVersions=fabric4903,neoforge4903`. Empty means "every version listed in
  `settings.gradle`".
- Applied by the `includeVersion` helper (`settings.gradle:33-43`) that every per-loader array
  now calls instead of `include` directly. Purely a configuration-time speedup: configuring all
  ~39 loader modules pulls in Loom/NeoGradle for each.
- **It also narrows what `build` and `publish` produce**, so release runs need
  `-Puniversal.devVersions=` to restore the full set.

## Build & run
- Requires JDKs 17, 21, and 25 available; Gradle toolchains auto-select per MC version
  (`UniversalLibraryPlugin.groovy:19-28`). CI installs them (`.github/workflows/build.yml`).
- `./gradlew build` — compiles every module that survives both filters (`settings.gradle` arrays
  and `universal.devVersions`); add `-Puniversal.devVersions= -Puniversal.devMods=` for a full,
  dogfood-free build.
- `./gradlew test` — there are effectively no active tests today (a stub
  `forge-api/v3955/src/test` exists but that module isn't included in the build).
- `./gradlew :fabric-api:v4556:runClient` — launch a dev Minecraft client for manual testing
  (standard Fabric Loom task); equivalent `runClient`/`runServer` tasks exist once
  Forge/NeoForge modules are wired in.
- `./gradlew publish` — publishes each subproject's shadowJar/remapJar to the Huskuraft Maven
  repo; requires `MAVEN_USERNAME`/`MAVEN_PASSWORD` env vars.
- `gradle.properties` sets `org.gradle.daemon=false` and `-Xmx16G` — builds are heavy (many MC
  versions get decompiled/compiled) and intentionally run without a persistent daemon.
- **NEVER delete build output.** Do not `rm -rf` any `build/` directory or its contents (e.g.
  `build/classes`, `build/resources`). Deleting them without a guaranteed successful rebuild
  leaves the dev client unable to load the mod (mixin `ClassNotFoundException`). To force a
  rebuild, use Gradle instead: `./gradlew <task> --rerun-tasks`, or the module's own `clean`
  task if the user explicitly asks for it.

## Adding a new abstraction
1. Define the interface in `common-api` under the appropriate `dev.huskuraft.universal.api.*`
   package.
2. Implement it under `dev.huskuraft.universal.vanilla.*` in each active version module,
   annotated with `@AutoService(YourInterface.class)`.
3. If the behavior differs per loader, add loader-specific glue under `...fabric.*`,
   `...quilt.*`, `...forge.*`, or `...neoforge.*` instead, still registered with `@AutoService`.
4. If Minecraft internals need patching, add a `@Mixin` class under
   `dev.huskuraft.universal.fabric.mixin` and register it in `fabric.mixins.json`.

## Conventions
- Java 17 minimum for `common-api`/`build-logic`; newer Minecraft needs Java 21, and 26.1+
  (data version >= 4764) needs Java 25 (see mapping in `UniversalLibraryPlugin.groovy:19-28`).
- 4-space indent, LF line endings, final newline (`.editorconfig`). Java import order: static
  imports, then `java.*`, `javax.*`, `org.*`, `com.*`, then everything else — each group
  separated by a blank line; no wildcard imports.
- No license header banners in source files.
- Never commit a value for `universal.devMods` / `universal.devVersions`, and never `git add`
  the `effortless/` checkout — it is a separate repo, and staging it creates a `160000` gitlink
  with no `.gitmodules`.
- Commit subjects follow Conventional Commits with the types already in use here (`feat`,
  `fix`, `build`, `docs`, `chore`, `release`), then a Sentence-case summary and no trailing
  period, e.g. `feat: Support dev mod`. They generally stay short — a handful of words is
  plenty, since the detail belongs in the body.
