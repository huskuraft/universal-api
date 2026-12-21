# AGENTS.md

## Overview
Universal API (`dev.huskuraft.universal`) is a Java library that lets a single Minecraft
mod codebase target **Fabric, Quilt, Forge, and NeoForge** across many Minecraft versions
(1.17.1 through 26.3) through one shared set of interfaces. It is built and maintained by
Huskuraft and is the foundation of the `effortless` mod. License: LGPLv3.

## Repository layout
- `common/` — pure, loader- and Minecraft-agnostic interfaces
  (`dev.huskuraft.universal.api.*`): core game model, events, gui, networking, rendering,
  math, tags, sound, plugin hooks. **Never** let Minecraft or loader-specific classes leak in
  here.
- `plugins/<integration>/` — everything for one optional third-party integration, grouped by
  integration then by concern: `plugin/` holds the loader- and version-agnostic
  `dev.huskuraft.universal.api.plugin.*` interfaces (→ `dev.huskuraft.universal:ftb-chunks-plugin-api`),
  and `<loader>/vNNNN` the `@AutoService` bridges (→ `…:ftb-chunks-fabric-api`). Kept out of
  `common` so it stays generic. Integrations covered: FTB Chunks, Open Parties and Claims.
  See "Plugin integrations" below.
- `fabric/`, `quilt/`, `forge/`, `neoforge/` — one Gradle subproject per
  Minecraft version, named after the Minecraft *data version* (e.g. `v4556` = 1.21.10).
  Each implements `common` for that loader + MC version.
- `build-logic/` — included build providing the `dev.huskuraft.universal.library`
  convention plugin plus per-loader plugins (`UniversalFabricPlugin`, `UniversalQuiltPlugin`,
  `UniversalForgePlugin`, `UniversalNeoForgePlugin`) that wire Loom/ForgeGradle/NeoGradle,
  shadow relocation, and publishing.
- `patch/`, `gradle/patch/patch.gradle` — internal `createPatch` helper that tries to replay a
  hand-made IntelliJ patch for one MC version across other version directories via string
  substitution. Experimental/fragile porting aid, not a general-purpose tool.
- `effortless/` — **not part of this git repo** (untracked; it's its own git checkout of
  `github.com/huskuraft/effortless`). It's the flagship mod that dogfoods this API, and it is
  **optional**: nothing in this build references it as a Gradle project, so universal-api
  builds fine without the checkout. It is only picked up when `universal.devMods` names it —
  see "Dev mods" below.

## Architecture
- Interfaces live in `common` under `dev.huskuraft.universal.api.*`.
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
  (`common/src/main/java/dev/huskuraft/universal/api/platform/PlatformLoader.java`) is a
  bespoke `ServiceLoader`-like resolver: it inspects each service impl's *package name*
  (`.fabric.`, `.quilt.`, `.forge.`, `.neoforge.`, `.vanilla.`) against the *current thread's
  context classloader package* to pick the right implementation (Quilt is allowed to load
  Fabric-marked services too, since Quilt runs Fabric mods).
- Mixins live in `dev.huskuraft.universal.fabric.mixin`, registered **by class name** (not
  wildcard) in `src/main/resources/fabric.mixins.json`, split into a common `mixins` list and
  a `client`-only list.

## Contracts every version module keeps
Minecraft changed each of these under the API at some point; the modules hide the change, so a
consumer sees the same thing everywhere. The visual test (`visual-test/`) is how they were found.

- **`Camera#rotation` is the pre-1.21 orientation.** 1.21 builds it as
  `rotationYXZ(PI - yaw, -pitch, 0)`, the old view turned 180 degrees about its own Y axis;
  `MinecraftCamera` turns it back. Passed through, everything a consumer turned to face the camera
  faced away, and culled world text vanished (1.21.1-26.1.2).
- **World text keeps vanilla's z.** From 1.21.2 vanilla draws the text background on the side of
  the glyphs that only works with its own name-tag pose, which is the API's camera-facing pose
  with z flipped, so the world-text path flips z (`textPose()`, or a `scale(1, 1, -1)` around the
  26.x submit). 1.21.1 still works unflipped; GUI text never flips (its shadow sits along -z).
- **`Renderer#renderText` returns where the text ends**, `x + width + (shadow ? 1 : 0)`, as
  `Font#drawInBatch` did up to 1.21.5. 1.21.6 made that void; returning the width instead put
  `EditBox`'s text after the cursor on top of the text before it.
- **`ClientTick` fires both phases once per tick.** NeoForge splits the tick into
  `ClientTickEvent.Pre`/`Post`, and only `Pre` was wired, so `Phase.END` never fired on NeoForge;
  Forge 1.20.6 reported `START` for both halves of its combined event. Effortless ticks on `END`.
- **The world render event's draws reach the frame.** Forge 1.17.1 (`RenderWorldLastEvent`) and
  1.18.1 (`RenderLevelLastEvent`) fire after vanilla's last flush, so the event ends with
  `bufferSource().endBatch()`; without it the last layer a consumer drew was lost.
- **Tooltips are placed inside the window.** Up to 1.19.4 they go through a vanilla `Screen`, which
  keeps them inside its own size: it must be `init` with the GUI-scaled window size, not 0x0.
- **Screens get no vanilla blur or menu background.** Up to 1.21.5 vanilla draws them inside
  `Screen#render`, which `MinecraftProxyScreen` overrides; 1.21.6 moved them before it, so the radial
  menu came out blurred. From there the proxy overrides `renderBlurredBackground` and
  `renderMenuBackground` (`extract*` from 26.1) to do nothing, which keeps the panorama and subtitles.
- **Screens open over the world.** 26.2 moved `Minecraft#setScreen` to `Gui#setScreen`, and
  `Minecraft#setScreenAndShow` is no stand-in for it: it also renders a frame without the level or HUD,
  so every API screen opened on a black frame. `MinecraftClient#setPanel` calls `gui.setScreen`.
- **A mesh looks its textures up before it opens a render pass**, as `RenderType#draw` does.
  `RenderSetup#getTextures` loads a texture the first time, and from 1.21.11 an upload while a pass is open
  throws, so the first outline effortless drew with an unloaded texture crashed 1.21.11-26.1.2.
- **A player with a mod joins a server without it, and the other way round, on every loader.** NeoForge
  refuses a connection missing a required channel and throws when sending on one the other side lacks, so
  `NeoForgeNetworking` registers its payloads `optional()` and sends only where `hasChannel` is true. Forge's
  channels accept any version and Fabric never checks. The mod then sees no session and stays off.
- **Text selection is additive blue** (`RenderLayers.GUI_TEXT_HIGHLIGHT`), as vanilla's own highlight
  is since 1.21.6, never a colour logic op: OR_REVERSE only ever applied on 1.21.2-1.21.11
  (1.17.1-1.19.4 have no colour logic state, 1.20-1.21.1 never wired it up, 26.1 removed it from
  pipelines), so the same `EditBox` looked inverted on some versions and plain on the rest.
- **`block_tinted` discards texels below alpha 0.1**, like vanilla's cutout shaders: the layer
  writes depth, and transparent planes (flowers, rails, torches up to 1.21.1) otherwise hide the
  rest of their own model.
- **Every layer draws with the API's own shaders and pipelines; shader packs are handed them.** Iris
  (and Oculus) only shows what it draws with the pack's programs. Up to 1.21.4 it swaps vanilla's
  shaders for them, so while a pack is in use (`ShaderPacks.isInUse()`) the layers give way to
  their vanilla twins (`MinecraftBuiltInShaders`), with the API's depth, blend and cull states kept.
  From 1.21.5 each pipeline is assigned a pack program once (`ShaderPacks.assignPipeline`).
  Both go through Iris's public API by reflection, so nothing depends on Iris. The tint rides in the
  vertex colour, which the pack's programs keep.
- **`-Duniversal.builtInShaders=true` draws with vanilla's shaders instead** (`Shaders.isBuiltIn()`,
  off by default): the twins on every frame up to 1.21.4, and from 1.21.5 vanilla's pipeline wherever
  one has the layer's depth and blend state (cutout for block previews, which neither blends nor draws
  back faces). Layers no vanilla pipeline matches, like edges drawn through terrain, keep the API's.

## Version modules
- Directory name `vNNNN` = Minecraft's data/world version (e.g. `v4556` → 1.21.10). Each
  module's `gradle.properties` sets `minecraft_version` and loader version.
- A version is included only if it passes **two** filters. First, it must be uncommented in the
  matching per-loader array in `settings.gradle` (`settings.gradle:45-146`). Directories for
  other versions exist on disk but are dead weight until re-enabled.
- Second, `universal.devVersions` narrows that set further — see "Dev versions" below.
- To add/re-enable a version: uncomment its entry in `settings.gradle`, make sure the `vNNNN`
  directory + `gradle.properties` exist, then build. Verify with `./gradlew projects`, which
  lists exactly what both filters let through.
- `quilt/vNNNN` directories currently contain only `gradle.properties` (no `src/`); the
  actual Quilt-flavored implementation (e.g. `QuiltPlatform`) lives inside the matching
  `fabric/vNNNN` module, since Quilt can load Fabric's compiled services directly — see
  `PlatformLoader` runtime resolution above.
- A module builds against the newest release of its group and lists the older ones in
  `minecraft_version_list` (`v4440` = 1.21.8 for 1.21.6–1.21.8, `v4790` = 26.1.2 for 26.1–26.1.2).
  Check a group by temporarily pointing `minecraft_version`/`fabric_version` at each older release
  and compiling; Fabric API builds only accept their own Minecraft version, so its API must hold too.
- 1.21.9 (`v4554`) is a copy of `v4556` (the vanilla sources are identical apart from block and
  entity hotfixes) with one difference: Fabric API for 1.21.9 has no `WorldRenderEvents` at all.
  `fabric/v4554`'s own `LevelRendererMixin` fires `ClientRenderEvents.WORLD` where 1.21.10's
  fabric-rendering-v1 fires `AFTER_ENTITIES`, inside the main pass lambda `method_62214` (unnamed
  in Mojang's mappings, so the intermediary name holds in dev and at runtime). NeoForge only ever
  shipped betas for 1.21.9, so `neoforge/v4554` builds on `21.9.16-beta`.
- Neighbouring versions sit on different sides of several API breaks, so a new module is a mix of
  its neighbours rather than a copy of one:
  - **1.21.6–1.21.8 (`v4440`)**: GUI render state like 1.21.10, but int-based input, immediate-mode
    world rendering, `GameProfile` getters and old FML like 1.21.5. `RenderType#pipeline()` came
    in 1.21.9, so the GUI reads the widened `CompositeRenderType#renderPipeline`. `neoforge/v4440`
    only claims 1.21.7–1.21.8: NeoForge 21.6 has no `ConfigureGpuDeviceEvent` or
    `ClientPacketDistributor`. Check a NeoForge group by looking up every NeoForge class the
    module imports in each release's universal jar, since only the newest one is compiled against.
  - **1.21.11 (`v4671`)**: still obfuscated, but already has `Identifier`, `RenderSetup` and a
    sampler-taking `TextureSetup`, and no `LINE_STRIP` or `DynamicTransforms.LineWidth`.
  - **26.1.x (`v4790`)**: like 26.2 except flat `withSampler`/`withUniform` lists, `VertexFormat.Mode`,
    a HUD still in `Gui`, and forward depth. Reverse-Z starts in 26.2, which is the only reason
    `v4903`/`v5023` invert their depth comparisons.
- Check mixin `INVOKE` owners, not only method names: 1.21.8's `pickBlock` calls
  `Screen.hasControlDown()`, 1.21.9+ `Minecraft.hasControlDown()`. Loom no longer runs the mixin
  AP, so nothing catches a wrong target before `runClient` crashes at class load.
- **A layer's tint is its `TintState`, multiplied into vertex colour on every version**, never a
  uniform: from 1.21.6 a `Uniform#set` never reaches the GPU (uniforms are buffers Minecraft fills per
  draw, and from 1.21.11 `TexturingState` callbacks are not run at all), and vanilla's shaders and
  a pack's programs, which layers can draw with, have none of ours. `MinecraftRenderLayer` keeps the colour and
  `MinecraftRenderLayer.tint` wraps the consumer (`MinecraftTintedVertexConsumer`, one per
  `VertexConsumer` API: `vertex`/`color` up to 1.20.6, `addVertex`/`setColor` from 1.21) in
  `renderBlockState` and `MinecraftBufferSource#getBuffer`, which mesh baking goes through too.
  **Known limitation:** block-entity previews (chests, signs…) have never been tinted on any
  version, because `renderBlockEntity` ignores its layer and draws with vanilla's render types.
  Fixing it means a tinting `MultiBufferSource` up to 1.21.8 (two `VertexConsumer` APIs before
  1.21.6) and a `SubmitNodeCollector` wrapper from 1.21.9; left undone as too large for now.

## Minecraft 26.3 (`v5023`)
26.3 replaced GLFW with SDL3 and moved rendering into `com.mojang.renderpearl`. Three
consequences that a straight copy of `v4903` does not survive:

- **Input is SDL, the API is GLFW.** Minecraft now speaks SDL scancodes (`InputConstants.KEY_A == 4`),
  1-based mouse buttons ordered left/middle/right, `SDL_KMOD_*` modifiers and `REPEAT == -1`, while
  `KeyCodes`, `InputKey`, `Window#isKeyDown` and every GUI widget (`button == 0` is a left click) keep
  GLFW values. Every crossing goes through `vanilla/input/MinecraftInputConvertor` — key mappings,
  `MinecraftKey#getValue`, `MinecraftWindow`, `MinecraftProxyScreen`, the fabric `KeyboardMixin` and
  NeoForge's `InputEvent.Key`. lwjgl-glfw is not on the classpath, so `GLFW.*` cannot be referenced.
- **SDL only sends text while text input is started**, and Minecraft starts it from its own
  `EditBox` focus. `MinecraftProxyScreen#updateTextInput` does the same for the API's widgets: on
  while a focused API `EditBox` can take input, off otherwise. Never keep it on for a screen's
  lifetime: on macOS, starting text input attaches a text view to the GL view and presents one black
  frame, so every API screen (the radial menu included) flashed black on opening.
- **Shaders go straight to SPIR-V through shaderc.** `#moj_import` is gone (use `#include`), every
  stage `in`/`out` needs `layout(location = N)`, add
  `#extension GL_ARB_separate_shader_objects : require`, and `gl_VertexID` is `gl_VertexIndex`. The
  `v4903` shaders do not compile on 26.3. `ShaderManager#apply` no longer sees the resource manager,
  so the fabric `ShaderManagerMixin` hooks the head of `reload` instead.
- **Pipelines are validated against the shader.** Every sampler or uniform block the GLSL uses must
  be in a bind group layout, and every vertex input must be in the vertex format, or compilation
  fails. A failing *required* pipeline aborts the whole resource reload. The API's `Shaders` didn't
  satisfy this: `LINES`, since removed, declared `POSITION_COLOR` but read `Normal` (`ENTITY_TRANSLUCENT`
  used to sample an unlisted `Sampler2` too, fixed in common). So `v5023` no longer registers the per-shader pipelines
  (nothing draws with them), and `MinecraftConvertor` also declares whatever samplers a layer's
  `RenderSetup` binds. Compile every layer pipeline at the title screen via
  `RenderSystem.getCompiledPipelineNullable(renderType.pipeline())` to check a change; that covers
  both the OpenGL and Vulkan (`preferredGraphicsBackend` in `run/options.txt`) backends.
- **"Improved transparency" (OIT, on with the Fabulous preset) crashes on our layers.** It sends
  every blended custom-geometry submit to the OIT phase, which throws
  *"Render type … does not have OIT pipelines set up"* since the API's layers have no
  `OitPipelineSet`. `MinecraftBufferSource#submitCustomGeometry` routes those into the solid phase
  instead; always submit level geometry through it, never `SubmitNodeCollector` directly.
  **Known limitation:** with Fabulous, translucent previews therefore draw before water and glass
  rather than sorted with them. Doing it properly needs an `OitPipelineSet` per translucent layer
  (depth bounds, transmittance, accumulate) and OIT variants of our shaders built on vanilla's
  `oit.glsl`; left undone as too large for now.

## Forge runs on ForgeGradle 7
- ForgeGradle 6 tops out at Gradle 8.14.4 — it targets the Gradle 8.1 API through Artifactural,
  which Gradle 9 removed — so the forge modules use **ForgeGradle 7** (`build.gradle:4-9`),
  which requires Gradle 9.3+ and is happy on the repo's 9.5.1 wrapper. Do not reintroduce FG6,
  and do not split `forge/` into a second Gradle root on an 8.x wrapper to keep it: that was
  tried in `88f857a` and reverted, because the premise below turned out to be wrong.
- FG7 has no `reobf` at all. The named → SRG pass is the standalone `net.minecraftforge.renamer`
  plugin, so `UniversalForgePlugin` registers `renameShadowJar` for data versions below 3837
  (1.20.5, where Forge switched to official names at runtime) and both
  `UniversalLibraryPlugin.groovy:177` and `forge/build.gradle:19` publish that task's output
  instead of `shadowJar`.
- **`accesstransformer.cfg` is in official names in source, and that is not a mistake.** FG7
  access-transforms *after* Mavenizer has remapped to official, so an SRG-named cfg silently
  no-ops and the build fails with ~23 `has protected access` errors. `RenameJar` is given
  `accessTransformers = true`, which rewrites the cfg into SRG alongside the classes, so the
  shipped jar still carries the names Forge's runtime expects below 1.20.5. Never convert the
  source copies back — verify with
  `unzip -p forge/vNNNN/build/libs/forge-api-*.jar META-INF/accesstransformer.cfg`, which must
  show `m_`/`f_` names while the source shows readable ones.
- `jar` → `dev`, `shadowJar` → `dev-shadow`, `renameShadowJar` → no classifier. Three tasks
  writing `build/libs` otherwise overlap on one file name and Gradle 9 fails
  `renameShadowJar`'s input validation. Same shape Loom imposes on the fabric modules.
- FG7 publishes LWJGL on the **java-runtime variants only** (they are OS-specific), so
  `implementation` alone leaves `org.lwjgl.glfw` off the compile classpath. The
  `minecraftClientLibraries` configuration re-resolves the Minecraft dependency with
  `Usage.JAVA_RUNTIME` and folds it into `compileOnly`; that stays correct across versions
  without pinning an LWJGL version per module.
- Mavenizer decompiles and recompiles Minecraft on the first configuration of each MC version,
  cached afterwards under `~/.gradle/caches/minecraftforge/forgegradle` (per machine) and
  `.gradle/mavenizer` (per checkout). Every forge module has been through it. It costs ~3.5 min
  per version on top of the downloads: ~1 min ForgeFlower decompile, ~1.3 min patch and
  recompile, the rest merging, renaming and writing the repo. No option skips the decompile;
  Forge's userdev ships source patches. The downloads (client/server jars, mappings) are the slow
  part when Mojang is (4.5 of 1.17.1's 6 min). Mavenizer keeps them in
  `.../mavenizer/caches/minecraft_tasks/<version>/` next to `<file>.cache` markers reading
  `manifest=<SHA-1 of the version in Mojang's version_manifest_v2.json>`, and accepts files put
  there by hand, so Loom's byte-identical `~/.gradle/caches/fabric-loom/<version>/minecraft-{client,server}.jar`
  can stand in. Check each file's SHA-1 against `version.json` first.
- **Every project requesting a given Forge GAV must declare the same access transformers.**
  Mavenizer's output repo is keyed by group/artifact/version alone and is shared by the whole
  build, so two projects disagreeing on the AT means whichever configures last overwrites the
  other's Minecraft. `plugins/*/forge/vNNNN` therefore adopts `forge/vNNNN`'s cfg
  (`plugins/build.gradle:76-88`) even though it has no use for it: without that, `:plugins:*`
  configures after `:forge:*`, strips the ATs, and `:forge:v2730:compileJava` fails with 24
  `has protected access` errors that point at the loader module and say nothing about plugins.
- `runClient` needs three things ForgeGradle 7 does not supply, all in `UniversalForgePlugin`.
  `--add-exports cpw.mods.bootstraplauncher/...=ALL-UNNAMED`, because Slime Launcher is the main
  class and reflects into a module that exports nothing. `-XstartOnFirstThread` on macOS clients,
  which the vanilla launcher adds and `runs.json` does not. And on Apple Silicon below 1.19, LWJGL
  substituted to 3.3.3 with its `natives-macos-arm64` dylibs unpacked and passed as
  `-Dorg.lwjgl.librarypath` — Minecraft pins LWJGL 3.2.x there and arm64 natives only exist from
  3.3.0. None of that affects the published jar; the LWJGL swap is verified not to change
  `MinecraftWindow`'s bytecode.
- Configuring `:plugins:*:neoforge:*` downloads Mojang's `version_manifest.json` through
  NeoGradle, so forge builds fail there intermittently when the network hiccups. It looks like
  `Uncaught exception while processing replacement of dependency net.neoforged:neoforge` and is
  unrelated to whatever forge change is in flight — just re-run.

## The common module's relocated jar
- `ConfigSerializer` and `ConfigFileStorage` expose night-config types in their signatures, and
  `shadowJar` relocates `com.electronwill.nightconfig` → `dev.huskuraft.universal.api.nightconfig`
  (needed because NeoForge ships its own night-config). So **every** consumer must see the
  relocated classes, or its imports won't resolve.
- `common/build.gradle:62-74` therefore makes `shadowJar` the artifact of the normal
  `apiElements`/`runtimeElements` variants and **clears their secondary variants**. Without that
  clear, Gradle hands out `build/classes` for compile avoidance on project dependencies — which
  has no relocated night-config — and silently undoes the whole thing.
- Consequence: `project(':common')` and the published `dev.huskuraft.universal:common-api`
  mean the same thing. Do not reintroduce a `configuration: 'shadowRuntimeElements'` opt-in;
  that split is what made effortless's `dev.huskuraft.universal.api.nightconfig.*` imports fail.
- night-config is `compileOnly` + `shadow`, never `implementation`: it is bundled relocated, so
  runtime scope would put a second, unrelocated copy on consumers' classpaths.

## Plugin integrations
Two layers, so the loader modules stay free of FTB Chunks / Open PAC entirely:

- `plugins/<integration>/plugin` — the interfaces a consumer calls. Zero Minecraft and zero
  third-party types, so **one artifact covers every loader and MC version**.
- `plugins/<integration>/<loader>/vNNNN` — the `@AutoService` bridge. Each loader uses its own
  provider, same as the loader modules — Loom for fabric, NeoGradle for neoforge, ForgeGradle 7
  for forge — since Minecraft is only needed to type-check the upstream signatures in
  `src/stub/java`. Output is then relocated `vanilla` → `${loader}` so `PlatformLoader` still sees
  a `.fabric.`/`.forge.`/`.neoforge.` marker in the service entry. Only Fabric on obfuscated
  Minecraft gets a `remapJar`, and no loader gets a rename: `src/main/java` here names no
  Minecraft type at all, and Forge is SRG only in its *members*, never its class names.

- **`src/stub/java` must stay its own source set.** It mirrors the upstream mod's API so the module
  can compile, and `jar`/`shadowJar` package only `main`'s output, so those mirrors never ship.
  Moving them into `src/main/java` would republish upstream's API surface *and* — since every body
  is `throw new RuntimeException("stub!")` — could shadow the real mod on a shared classpath and
  make the integration throw instead of work. Verify with
  `unzip -l <jar> | grep -E 'dev/ftb/|xaero/'`, which must be empty.
- Wire it as `sourceSets.stub.compileClasspath += configurations.compileClasspath` and
  `sourceSets.main.compileClasspath += sourceSets.stub.output`. Going through
  `sourceSets.main.compileClasspath` for the first half instead of the *configuration* makes
  `compileStubJava` depend on itself.
- Modules are discovered from disk by `settings.gradle:30-50` — no `include` line to add.
- `vNNNN` is the data version of the Minecraft the variant is built against, same as the loader
  modules, and it serves the versions in its `minecraft_version_list`. The boundaries that
  forced a new variant are **not** the directory names: the FTB Chunks API moved from
  `ftbchunks.data` to `ftbchunks.api` at 3442, and Minecraft stopped being obfuscated at 4764.
  So `fabric/v3465` lists 1.20–1.21.11 and `fabric/v4903` 26.1+ — the 26.1 loader modules
  (`v4790`) use the `v4903` plugin artifact, not `v3465`. `checkPluginApis` fails unless every
  version a loader module claims is in exactly one variant's list, and each list stays on its own
  side of 4764 (`unobfuscated`).
- A variant's jar is published once per loader module in its list, with that module's classifier
  (`open-pac-neoforge-api:<version>:1.21.1` is the `v3839` jar), so a mod's `targets` find bridges
  by the same Minecraft version as the loader jars. Same bytes under each classifier; never copy a
  variant to another `vNNNN` to get one.
- **Each bridge artifact has exactly one publication**, on its loader group
  (`:plugins:open-pac:neoforge`), collecting every variant's jar; the variants only set
  `bridgeJar` and `bridgeClassifiers`. Nebula's release repository is create-only, so a publication
  per variant uploaded the shared POM twice and the release failed with `409` (Maven local overwrites,
  so only a create-only server shows it). Check a release change with `--dry-run`: every artifact
  must have one `publish*PublicationToHuskuraftRepository` task across all CI parts.
- `common-api` also publishes `common-api:<version>:targets@json` (`TargetIndexTask`, registered as
  `generateTargets` in `common/build.gradle`): each loader's modules (`minecraft_version`,
  `minecraft_version_list`) and each integration's interface and bridge artifacts with the classifiers
  they are published under (`TargetIndexTask.getBridgeClassifiers`, which `plugins/build.gradle` uses
  too; Quilt points at Fabric's bridges). The universal gradle plugin expands a mod's `minecraft` and
  `loaders` from it, and adds the bridges of each `*-plugin-api` the mod depends on, so a new module or
  bridge reaches mods with a `common-api` bump. Raise `formatVersion` only for a change older plugins
  cannot read.
- Official-name loaders have one more boundary: 1.21.11 (4671) renamed `ResourceLocation` to
  `Identifier`, which Open PAC's API takes, so the 1.20.6 NeoForge variant would throw
  `NoSuchMethodError` on the first claim lookup there. Hence `open-pac/neoforge/v4671` (the
  `v4903` stubs, built against 1.21.11). Fabric is unaffected (intermediary `class_2960` never
  changed), and FTB Chunks' API takes `ResourceKey`, which kept its name.
- `plugin_guards` in a variant's `gradle.properties` lists bridge classes that load only when an
  upstream class exists (`<bridge class>:<upstream class>`). For an API only newer releases
  have, put the calls in such a class behind a `Class.forName` check, with a fallback. Example:
  Open PAC's `IChunkProtectionAPI` is missing up to 0.8.1, so `OpenPacPluginImpl$ChunkProtection`
  guards it and the owner rule is the fallback. `checkPluginApis` skips a guarded class's
  references only on releases without its upstream class, and checks them in full elsewhere.
- Bridges call no Minecraft *member* by name (only constructors, `values()` and `name()`): one
  bridge serves several versions, and Forge below 1.20.5 runs on SRG member names. See
  `OpenPacPluginImpl`'s `Direction.UP` lookup.
- `plugin_min_version` in a variant's `gradle.properties` is the oldest upstream release it
  supports. `ftb-chunks/*/v3465` sets 2001.1.3: 2001.1.2, the first 1.20.1 release, still had
  the API in `ftbchunks.data`, so there the bridge fails to link and the plugin reads as absent.
- To add an era: copy the newest variant to `vNNNN` (the data version it is built against), update
  its `src/stub/java` and `gradle.properties` (`minecraft_version`, `minecraft_version_list`,
  `java_version`, `unobfuscated`, `plugin_version`), and take the versions it now serves out of the
  older variant's list. A new loader module needs its versions added to one variant's list per
  integration. Nothing in `settings.gradle` or `build-logic` changes. Then run
  `./gradlew checkPluginApis`: the stubs are hand-written, and only that check sees the real mods.
- **Do not retarget a variant in place.** `da6f702` moved the ftb-chunks stub from 1.17.1 to
  26.2/Java 25 instead of branching it, which orphaned the whole 1.21.x band — every module in
  it failed with *"only compatible with JVM runtime version 25 or newer"*. The stub copies are
  byte-identical siblings, so a fix in one must be replayed into the others.
- Every module under `plugins/` gets `group = dev.huskuraft.universal.<integration>`, because leaf
  names repeat (both integrations have a `plugin`, several have a `v0` and a `v4764`) and a
  shared group makes them resolve to the same GAV, so Gradle silently substitutes one module for
  another on a classpath carrying both. The publication pins `groupId` back to
  `dev.huskuraft.universal`, so published coordinates are unaffected.

- **Never reintroduce a `dev.ftb.*` / `xaero.pac.*` import into the loader modules.** The impls must not
  touch `vanilla.core.MinecraftConvertor` either — that is an internal, relocated, per-version class,
  and depending on it is what previously forced one impl copy per Minecraft version. Convert
  coordinates through the plugin-api types instead (`world.getDimensionId().reference()`,
  `blockPosition.x() >> 4`).
- Far fewer variants are needed than there are MC versions: these classes only *name* Minecraft
  types and call no Minecraft method, so intermediary ids and official class names stay valid across
  a whole era. 13 modules cover what used to be 238 duplicated source files.

## Update checks
- `UpdateChecker.check(modId)` (common) asks `https://mods.huskuraft.dev/api/mods/<modId>/updates` for the newest
  version for the running Minecraft version and loader, and works the same on every loader: never use a loader's own
  mechanism (Forge's `updateJSONURL`, Mod Menu). The file is served by `apps/mods` in `huskuraft/huskuraft-dev`
  (`updatesOf`), from what it mirrors from Modrinth, so the mod must be listed in that app's `mods.json` under its mod id.
- A full release is only told about full releases; a pre-release (`-beta.1`) about anything newer. Quilt falls back to
  Fabric's entry. Offline, unlisted or unreadable answers are no update, never an error.
- The answer is parsed with the bundled night-config (`JsonFormat`), not Gson. Its keys must have no dots, which
  night-config takes as paths, so the file lists entries (`{ minecraft, loader, release, latest }`) rather than
  keying them by Minecraft version.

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
  the common module's **shadowJar** (`configuration: 'shadowRuntimeElements'`,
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

### CI split (`universal.loaders`, `universal.plugins`)
- Most of a cold build is each loader's Minecraft setup for every version (Forge's Mavenizer and
  NeoGradle decompile, patch and recompile Minecraft; Loom remaps it), and nothing of it fits
  GitHub's cache. So `build.yml` and `release.yml` run one job per part on its own runner:
  `-Puniversal.loaders=none` (common and the plugins), `fabric,quilt`, `forge`, `neoforge`, the
  loader jobs with `-Puniversal.plugins=false`. Each artifact is published by exactly one job
  (`publish` in the first, `:<loader>:publish` in the others).
- `universal.loaders` filters the per-loader arrays in `settings.gradle` like `universal.devVersions`;
  a value naming no loader (`none`) includes none. `universal.plugins=false` leaves `plugins/` out.
- Bridge classifiers (`plugins/build.gradle`) and the targets index read `gradle.universalModules`,
  every module the arrays list, filtered or not, so the job without loader modules still publishes
  them all.
- The part jobs run on `ubuntu-latest-l`, the organization's GitHub-hosted 4-core runner (150 GB
  disk, billed per minute even for public repositories). `build.yml` runs by hand only; it is also
  the only workflow that saves the part caches (on `master`), since a tag run's cache can't be
  restored by the next tag. Run it once after changing a part's versions so releases start warm.

## Local tests (`./gradlew verify`)
Never run by CI, by request: CI runs `build` and `test`, which only pick up `src/test` and what
`check` depends on, so every test here has a source set and task of its own. Keep it that way;
do not attach any of them to `check`, `test` or `build`. `./gradlew verify --continue` runs all of
it (about 7 minutes; add `-Puniversal.devVersions=fabric4325` to keep configuration small, the
checks read every module from disk regardless).

- `:common:localTest` — JUnit 5 in `common/src/localTest`: math, positions and directions,
  network encoding (VarInt/VarLong, strings, `NetByteBuf`), `Style`/`ChatFormatting`, colours,
  `PlatformLoader`. Platform services are faked through ordinary service files
  (`testing/FakeContentFactory`, whose package carries no loader marker); `FakeText` follows
  Minecraft's semantics where they matter (`getString` includes the siblings).
- `:dev-mods:localTest` — the dev mods' own tests (`<checkout>/src/localTest/java`, e.g.
  effortless's structure builders, undo stack and pattern contexts). A dev mod declares the
  published `common-api`, which lags this repo, so it never compiles alone; `:dev-mods` compiles
  its sources against `:common` and the integration APIs instead, and only exists when
  `universal.devMods` names a checkout (settings.gradle), so a plain clone and CI never see it.
- `staticCheck` — no game needed; each check writes `build/static-check/<name>.txt` and
  `staticCheck` fails once at the end:
  - `checkShaders`: every sampler/uniform the GLSL uses is declared (the JSON up to 1.21.4, the
    `Shaders.java` definitions on pipeline modules), and pipeline vertex inputs come from the
    declared vertex format.
  - `checkMixins`: every Fabric mixin's target class, injected method, `@At` call/field,
    `@Shadow` and `@Accessor`/`@Invoker` exists in every version of `minecraft_version_list`,
    read with ASM from Loom's cached named jars (an uncached version is noted, not failed).
  - `checkLoaderApis`: Forge/NeoForge classes a module imports exist in the newest loader
    release of every older version it claims (the loader's own jar only; FML, the event bus and
    `distmarker` ship separately and are skipped). Jars cache in `~/.gradle/caches/universal-static-check`.
  - `checkPluginJars`: builds every `plugins/` jar and fails if one ships `dev/ftb/` or `xaero/`.
  - `checkAccessTransformers`: every Forge/NeoForge AT entry (official names in source, Forge too)
    names a class, field or method that the class itself declares in every version of
    `minecraft_version_list`, read from Loom's named jars. The loaders skip an entry that matches
    nothing, so stale ones pile up silently; 115 had, in the NeoForge 1.21.5–1.21.10 modules.
  - `checkPluginApis`: links every `plugins/` bridge jar against the **real** upstream mods, since
    the build only ever sees the stubs. Each upstream reference in the published jar (class,
    method by exact descriptor and invoke kind, field, and the constants javac inlined from the
    stubs) must resolve in the oldest and newest release of every Minecraft version in the variant's
    `minecraft_version_list`, which must cover the loader modules (see "Plugin integrations"). FTB Chunks, FTB
    Library and FTB Teams come from maven.ftb.dev, Open PAC from Modrinth; jars cache under
    `~/.gradle/caches/universal-static-check/plugins`. A variant's `plugin_min_version` skips older
    upstream releases it knowingly does not support.
- Plugin unit tests: `FindPluginTest` (common) pins every way an integration can be missing to an
  empty `findPlugin`, and effortless's `ClaimInterceptorTest` covers the claim decisions and
  which plugin each side asks. The bridges themselves have no unit test; `checkPluginApis` is
  what verifies them.
- Each check was proven able to fail by planting a known past bug (`Minecraft.hasControlDown` in
  the 1.21.8 pick-block mixin, NeoForge 21.6 for `neoforge/v4440`, a used sampler missing from a
  JSON shader); `checkPluginApis` found two real ones on its first run. After changing a check,
  plant one again before trusting an "ok".

## Visual test (`visual-test/`)
One harness, written against the common API only, shoots the same scenes on every version; the
report compares each version's screenshots with a reference version's. Every loader has a
`runVisualTest`: a Loom run (fabric), a NeoGradle `visualTest` run of type `client` (neoforge), and
on forge a reconfigured `client` run, because ForgeGradle 7 looks a run's launch settings up in
Forge's runs.json by the run's own name.

- Run: `./gradlew visualTest -Puniversal.devVersions=fabric4325,fabric5023` (always list the
  modules: configuring every forge module runs Mavenizer). The reference must be among them; it
  defaults to `fabric/v4325`, override with `-Puniversal.visualTest.reference=fabric/vNNNN`. Report:
  `build/visual-test/report/index.html`. `-Puniversal.visualTest.strict=true` fails on any FAIL.
  About 25-40 s per module once Minecraft is cached.
- Switched on by `-Puniversal.visualTest[=mode]` or any requested task containing `visualTest`.
  While on, `universal.devMods` is ignored: the harness must be the only client entrance, and the
  pictures should show the API alone. `compileJava` takes the spliced source set as an input, so
  toggling recompiles from a clean output; incrementally, AutoService keeps stale
  `META-INF/services` entries and the next launch dies with a `ClassNotFoundException`.
- Layout: `src/main/java` is the runner (`VisualTestRunner`: a list of steps advanced on client
  ticks) and the scenes; `versions/vNNNN` the only Minecraft-facing code (`VisualTestHooks`: open a
  world, screenshot, hide the HUD, run a command, answer prompts), the newest folder at or below
  the module's data version, **named after the first data version it serves** (`v2730` 1.17.1,
  `v2860` 1.18, `v3105` 1.19, `v3698` 1.20.3, `v3837` 1.20.5, `v4435` 1.21.6, `v4903` 26.2: the
  world-open call, screenshot signature and screen/HUD accessors changed at each); `template/` the
  `options.txt` and world copied into the module's `run-visual/` before each run. Compile every
  module with `-Puniversal.visualTest` before a long run: a hook that stops compiling ends the run.
- Scenes: each is shot off and on, and the report compares only the pixels that differ between the
  two, so vanilla's own drift (textures, sky) does not count. World scenes draw an opaque backdrop
  and use absolute coordinates in front of a camera at (0.5, 100, 0.5) looking north; GUI screens
  paint their own background and pin the mouse off-screen. The layers copy effortless's.
  Scene names are matched across versions, so never rename one casually.
- `template/saves/visual-test/level.dat` comes from 1.17.1, since worlds only upgrade:
  `./gradlew :fabric:v2730:runVisualTest -Puniversal.visualTest=bootstrap -Puniversal.devVersions=fabric2730`
  recreates it. `options.txt` is in 1.17.1 format with `version:2730`, so newer versions convert
  it, plus keys only newer versions read; the report shows each run's resulting options (up to
  1.21.1 the game does not rewrite the file, so those columns show the template).
- Things a run must not rely on, each found the hard way:
  - The player saved in `level.dat`: 26.1+ keeps player data per UUID and a dev run gets a new
    one each launch, so the runner places the camera with `/gamemode` and `/tp` on every version.
  - Opening without prompts: 26.1+ asks to back up any pre-26.1 world, then "World upgraded,
    join now?". `VisualTestHooks.answerPrompt` answers exactly those.
  - A grabbed mouse: it turns the camera whenever it moves, so it is released every tick.
  - `Screenshot.grab` creating its folder: it uses `mkdir`, not `mkdirs`.
- NeoForge and Forge specifics:
  - NeoForge's dev runs only put a classpath jar in the game layer if its manifest says
    `FMLModType`; `common-api` carries `GAMELIBRARY`, or the loader modules fail with
    `NoClassDefFoundError: .../platform/Entrance`.
  - The run task has a 2-minute Gradle timeout, since a client whose mod fails to load sits on its
    error screen and the harness never starts. Asset downloads count against it: Forge's launcher
    fills `~/Library/Application Support/minecraft/assets`, NeoGradle its `ng_execute` cache, and
    both can be seeded from Loom's `~/.gradle/caches/fabric-loom/assets/objects` (files are named
    by hash). A broken NeoGradle step can come from a truncated file or another checkout's path in
    `~/.gradle/caches/ng_execute`, which it copies back on every build.
  - How a Forge dev run finds the mod changed twice, and `UniversalForgePlugin` covers each:
    up to 1.20.1 Forge's runs.json sets `MOD_CLASSES={source_roots}`; 1.20.2's loader still reads
    `MOD_CLASSES` but its runs.json dropped it, so the run tasks set it themselves; 1.20.3+
    (ForgeBootstrap) makes every classpath folder a module, so from 1.20.2 classes and resources
    compile into one folder, `build/sourceSets/main`, as Forge's MDK does. Without this `runClient`
    finds no mod (1.20.2) or "constructed 0 mods" (1.20.4+). FG7's `mods { }` block does not help.
  - Forge 1.19.x asks "Worlds using Experimental Settings are not supported" with its own
    `ConfirmScreen` (title `selectWorld.backupQuestion.experimental`), not vanilla's
    `BackupConfirmScreen`; `answerPrompt` proceeds through it.
  - Forge 1.17.1-1.18.2 on Apple Silicon: every LWJGL with arm64 natives bundles GLFW 3.4, which
    makes the icon call fatal ("GLFW error 65548: Regular windows do not have icons on macOS"),
    so the window never opens. GLFW 3.3 cannot stand in (those LWJGLs require 3.4 functions), so
    `runClient`/`runVisualTest` take an opt-in `-Puniversal.glfwLibrary=<path>` (passed as
    `-Dorg.lwjgl.glfw.libname`, like Prism Launcher's "use system GLFW") pointing at a GLFW 3.4
    whose macOS icon call is a no-op. Not built by Gradle, so nobody needs CMake to build the
    repo. Build it once (needs Command Line Tools and `brew install cmake ninja`; going through
    the CLT paths works even when the Xcode license is not accepted):
    ```sh
    curl -LO https://github.com/glfw/glfw/releases/download/3.4/glfw-3.4.zip
    echo "b5ec004b2712fd08e8861dc271428f048775200a2df719ccf575143ba749a3e9  glfw-3.4.zip" | shasum -a 256 -c
    unzip -q glfw-3.4.zip
    perl -0pi -e 's/_glfwInputError\(GLFW_FEATURE_UNAVAILABLE,\s*"Cocoa: Regular windows do not have icons on macOS"\);/\/\/ Ignored, as in GLFW 3.3./' glfw-3.4/src/cocoa_window.m
    CLT=/Library/Developer/CommandLineTools
    SDKROOT=$CLT/SDKs/MacOSX.sdk CC=$CLT/usr/bin/clang cmake -S glfw-3.4 -B glfw-build -G Ninja \
        -DBUILD_SHARED_LIBS=ON -DGLFW_BUILD_EXAMPLES=OFF -DGLFW_BUILD_TESTS=OFF -DGLFW_BUILD_DOCS=OFF \
        -DCMAKE_BUILD_TYPE=Release -DCMAKE_OSX_ARCHITECTURES=arm64
    SDKROOT=$CLT/SDKs/MacOSX.sdk cmake --build glfw-build
    ```
    then put `universal.glfwLibrary=<absolute path>/glfw-build/src/libglfw.3.dylib` in
    `~/.gradle/gradle.properties` (per machine; never in the repo's `gradle.properties`). The
    `perl` line must leave no "Regular windows do not have icons" in `cocoa_window.m`. Without
    the property the run logs a warning pointing here and the client quits at window creation.
- Repeat runs of one version are pixel-identical or well under 1% apart, so a WARN or FAIL between
  versions is a real difference. Root `build.gradle` looks the run tasks up with `tasks.names`:
  NeoGradle answers `findByName('runSomething')` by trying to create that run.

## Build & run
- Requires JDKs 8, 17, 21, and 25 available (8 only for Forge's renamer, `renameShadowJar`, below 1.20.5); Gradle toolchains auto-select per MC version
  (`UniversalLibraryPlugin.groovy:19-28`). CI installs them (`.github/workflows/build.yml`, split as
  in "CI split" above) and
  passes `-Porg.gradle.java.installations.fromEnv=JAVA_HOME_8_X64,...`: there is no toolchain
  resolver, and Gradle ignores setup-java's variables unless told to read them.
- `./gradlew build` — compiles every module that survives both filters (`settings.gradle` arrays
  and `universal.devVersions`); add `-Puniversal.devVersions= -Puniversal.devMods=` for a full,
  dogfood-free build.
- `./gradlew test` — runs nothing: CI runs `build` and `test`, so the real tests are kept out
  of both (see "Local tests"). An empty `forge/v3955/src/test` exists with no test wiring.
- `./gradlew verify` — the local tests and static checks; see "Local tests".
- `./gradlew :fabric:v4556:runClient` — launch a dev Minecraft client for manual testing
  (standard Fabric Loom task); the forge modules get `runClient`/`runServer`/`runGameTestServer`
  from ForgeGradle 7's `minecraft { runs { register(...) } }` block.
- `./gradlew publish` — publishes each subproject's shadowJar/remapJar/renameShadowJar to the
  Huskuraft Maven repo; requires `MAVEN_USERNAME`/`MAVEN_PASSWORD` env vars.
- `gradle.properties` sets `org.gradle.daemon=false` and `-Xmx16G` — builds are heavy (many MC
  versions get decompiled/compiled) and intentionally run without a persistent daemon.
- **NEVER delete build output.** Do not `rm -rf` any `build/` directory or its contents (e.g.
  `build/classes`, `build/resources`). Deleting them without a guaranteed successful rebuild
  leaves the dev client unable to load the mod (mixin `ClassNotFoundException`). To force a
  rebuild, use Gradle instead: `./gradlew <task> --rerun-tasks`, or the module's own `clean`
  task if the user explicitly asks for it.

## Adding a new abstraction
1. Define the interface in `common` under the appropriate `dev.huskuraft.universal.api.*`
   package.
2. Implement it under `dev.huskuraft.universal.vanilla.*` in each active version module,
   annotated with `@AutoService(YourInterface.class)`.
3. If the behavior differs per loader, add loader-specific glue under `...fabric.*`,
   `...quilt.*`, `...forge.*`, or `...neoforge.*` instead, still registered with `@AutoService`.
4. If Minecraft internals need patching, add a `@Mixin` class under
   `dev.huskuraft.universal.fabric.mixin` and register it in `fabric.mixins.json`.

## Conventions
- Java 17 minimum for `common`/`build-logic`; newer Minecraft needs Java 21, and 26.1+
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
  period, e.g. `feat: Support dev mod`. Keep them to a handful of words, **subject only, no body**,
  one commit per change. Commit only when asked; never push or tag unless asked.
- Don't ration the context window: read whole files and full command output rather than
  narrow slices, and never trade correctness for token savings.
- Follow the existing codebase's style and patterns (here and in `effortless/`), and change only
  what the task needs. Extend what exists, in its own shape: add a field to the existing record, a
  row to the existing screen, a key to the existing serializer. Never replace, rename or
  restructure existing classes, screens, settings, file formats or user-facing names unless asked.
  The limits overhaul that swapped `ConstraintConfig` and the General Settings screens for new
  classes and a new "Building Limits" screen was reverted for exactly this reason.
- New code must look like its neighbours: copy the shape of the nearest existing class
  (`EffortlessClientTagConfigStorage`, `ClientConfigTagSerializer`), use `TAG_*` constants, the
  `RecordTag` helpers (`putTag(key, value, serializer)`, `getTag(key, serializer)`) and `FileType`
  adapters instead of hand-rolled IO or private records. Keep it plain and easy to read: no clever
  generic machinery, long chained expressions or abstractions the codebase doesn't already use.
- Don't add comments unless they're necessary: only a rare one-line `//` comment for a reason the
  code can't show. No `/** */` Javadoc, no section-divider comments, no comments restating the code.
- User-facing text follows the existing copy's tone; never invent a new one. Reuse an existing
  sentence when one fits, keep labels in the existing style (`Allow Break Blocks`, `Max Reach Distance`,
  `Whitelisted Items`), and draft new text as a before/after list for review first.
- A settings row gets its description with `setDescription(Text.translate("<label key>.tooltip"))`;
  `SettingOptionsList` shows it with the existing `Hold [Shift] for Summary` tooltip, like the
  buttons in `EffortlessSettingsScreen`. Write one or two plain sentences ending with a period: server
  rules as "Whether players can …" (like `effortless.settings.far_reach.tooltip`), client options as
  "Show …" / "Start …" (like the passive mode tooltip), limits as "The maximum number of blocks
  players can … at once."
- Never draw plain text straight on a panel screen: only the title (`TITLE_COLOR`) sits on the panel.
  Every other text goes inside a dark container (an entry list, a settings row, a preview box), whose
  text colours are made for that background; gray `ChatFormatting` text on the light panel is wrong.
- Translations: every new or changed English string goes into all 20 language files the same day, in
  `en_us.json`'s key order, one language at a time, using that file's own words and vanilla's terms
  (item, block, creative mode). Never pass a vanilla key (`narrator.select`) or a raw sentence to
  `Text.translate`; give it an `effortless.*` key. Check every file has `en_us`'s keys in its order
  and the same `%s`. Write translations yourself; don't take a community PR's text.
- Option icons are 16×16 in the existing style (`#292929` outline, the existing greens). Build new ones
  from existing icons' pixels (mirror, recolour, combine) rather than drawing a new style.
- Effortless saves data as gzipped NBT files under the game folder, `effortless/<kind>/<uuid>.effortless`
  (`transformers/`, `history/`; `library/` later), never in the TOML: a root `Version` (the file
  format, like Litematica's; skip files with a newer one, never delete them) plus the content in a
  wrapper (`Transformer: {…}`, `Snapshot: {…}`), through `EffortlessFiles`. Keys are PascalCase
  except vanilla's `id` (type) and `UUID` (identity); Minecraft data inside keeps its own keys and a
  `DataVersion` (`World#saveItemStack`, `ContentFactory#saveBlockState`).

## Working in this workspace
- Make all the changes first, then test once, scoped to the modules touched. Don't start builds,
  launches or long test runs unasked; when the user is iterating on UI, relaunch their dev client
  after each change. Ask few questions: when the request is clear, do it.
- Dev clients: close the previous one by PID first, then launch detached (`setsid`/`nohup`, output
  to a log): a foreground client dies with the next message. `run/options.txt` uses
  `overrideWidth:320`/`overrideHeight:240`. Never run `visualTest`, or a build with other
  `universal.devMods`, on a module whose dev client is open: it replaces the module's classes and
  the client dies with `NoClassDefFoundError` on the next class it loads.
- Other agents work in these checkouts too. Check `git status` first, and never commit, revert or
  rewrite their uncommitted work unless asked.
- GitHub writes (issues, PRs, releases, pushes) go as `huskcasaca`, not `gh`'s active account:
  `GH_TOKEN=$(gh auth token -u huskcasaca) gh …`. Issue comments are one line.
- Never revoke tokens or change proxy settings unless asked.
- effortless's Gradle 8.11 can't run on the machine's default Java (25 early access): build it with
  `JAVA_HOME=$(/usr/libexec/java_home -v 21)`. Its unit tests run from here: `./gradlew :dev-mods:localTest`.
- Production checks use Prism Launcher (`~/Applications`), with instances built only from Modrinth
  files; set `checkForUpdates = false` in their `effortless-client.toml` so tests don't count in the
  update stats.

## Releasing
- **Universal API:** a `release: X.Y.Z` commit changing only `version` in `gradle.properties`
  (keep local dev values out), push `master`, then tag `vX.Y.Z`. `release.yml` publishes to
  `repo.huskuraft.dev` (~8 min when the caches are warm) and makes the GitHub release; check every
  artifact's `maven-metadata.xml` says `latest = X.Y.Z`.
- **effortless**, as for 4.0.0-alpha.1 to beta.1:
  1. Release Universal API first if needed, then bump `common-api` and both `*-plugin-api` in
     `build.gradle`. Build all 21 jars and run the unit tests.
  2. One pull request per change, the dependency bump first, each merged right away (merge commit)
     without waiting for checks; `Fixes #n` closes issues.
  3. A `## <version> (<date>)` section in `CHANGELOG.md`, bullets ordered Ported, Added, Revamped,
     Changed, Fixed, each ending with its PR; commit `chore: Update CHANGELOG`, then
     `release: <version>` (only `version` in `gradle.properties`). Bullets are short and plain: no
     quotes, apostrophes, commas or notes in brackets, lowercase except names, no list of every
     Minecraft version ("Ported to 1.21.5 through 26.3"), and nothing without a PR.
  4. Push `master`, then tag `v<version>`; `release.yml` attaches the 21 jars with the changelog
     section as notes.
  5. Modrinth: token in `~/.config/huskuraft/modrinth-token`; one version per jar, with the previous
     release's game versions and loaders, type from the version suffix. Upload one first, and keep
     your own record of uploads: Modrinth's version list lags minutes, so trusting it uploads duplicates.
  6. CurseForge project **676885** (685018 in old config is a deleted project). Its API is behind a
     Cloudflare check from this machine, so upload from a Chrome tab on `minecraft.curseforge.com`,
     each jar fetched from Modrinth's CDN with its SHA-1 checked; the client and server environment
     tags are required.
  7. `mods.huskuraft.dev` mirrors Modrinth every 30 minutes, which is where the in-game update hint
     looks.
