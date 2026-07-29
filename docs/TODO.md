# TODO

Deferred work items. Delete entries once done.

## Colour logic ops (`LogicOp` / `ColorLogicState`) are mostly dead — decide removal vs. replacement

### Current state

`LogicOp` is used in exactly one chain in the whole API surface:

```
Shaders.GUI_TEXT_HIGHLIGHT           .withColorLogic(LogicOp.OR_REVERSE_LOGIC)          common-api/.../renderer/Shaders.java:156
  -> RenderLayers.GUI_TEXT_HIGHLIGHT .setColorLogicState(OR_REVERSE_COLOR_LOGIC)        common-api/.../renderer/RenderLayers.java:77
    -> EditBox                       renderer.renderRect(RenderLayers.GUI_TEXT_HIGHLIGHT, i, j, k, l, 0xFF0000FF)
                                                                                        common-api/.../gui/input/EditBox.java:471
```

`RenderLayers.NO_COLOR_LOGIC` is never referenced outside the `RenderState` builder default.
Nothing in `effortless` touches any of it.

Only **four** modules still wire it up — `fabric-api/v4325`, `fabric-api/v4556`,
`neoforge-api/v4325`, `neoforge-api/v4556` — via `builder.withColorLogic(...)` (e.g.
`neoforge-api/v4556/.../MinecraftConvertor.java:297,312`). Everywhere else it is inert:

- `v2730`–`v4189` on every loader — the conversion is commented out (e.g.
  `fabric-api/v2730/.../MinecraftConvertor.java:315`,
  `MinecraftRenderStateFactory.java:77`) and `MinecraftShader#getColorLogic()` returns `null`
  (`MinecraftShader.java:73`).
- `*-api/v4903` — Minecraft 26.1 removed colour logic ops from the render pipeline
  (and `ConfigureGpuDeviceEvent#enableLogicOp` from NeoForge), so it cannot be implemented.

Note this depends on `universal.devVersions` (see AGENTS.md → Dev-only properties). Empty — the
committed default — builds all 39 loader modules, so v4325/v4556 **are** included and the
abstraction is not dead in a default build. It only looks fully inert under a narrow local
filter such as `universal.devVersions=fabric4903,neoforge4903`.

### Knock-on bug

Because the logic op is silently ignored, `EditBox` text selection now draws an **opaque blue
`0xFF0000FF` rect with `TRANSLUCENT` blend over the text** instead of inverting it. Broken on
v4903 and on every module where the conversion is commented out (`v2730`–`v4189`); only
`v4325`/`v4556` still invert correctly.

Vanilla hit the same wall in 26.1 and replaced the logic op with two blend functions:

```java
// net/minecraft/client/renderer/RenderPipelines.java:716 (26.2)
public static final RenderPipeline GUI_INVERT = register(
    RenderPipeline.builder(GUI_SNIPPET).withLocation("pipeline/gui_invert")
        .withColorTargetState(new ColorTargetState(BlendFunction.INVERT)).build());
public static final RenderPipeline GUI_TEXT_HIGHLIGHT = register(
    RenderPipeline.builder(GUI_SNIPPET).withLocation("pipeline/gui_text_highlight")
        .withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE)).build());

// net/minecraft/client/gui/GuiGraphicsExtractor.java:243 (26.2)
public void textHighlight(int x0, int y0, int x1, int y1, boolean invertText) {
    if (invertText) {
        this.fill(RenderPipelines.GUI_INVERT, x0, y0, x1, y1, -1);
    }
    this.fill(RenderPipelines.GUI_TEXT_HIGHLIGHT, x0, y0, x1, y1, -16776961);
}
```

`common-api`'s `BlendFunction` currently has `NO, ADDITIVE, LIGHTNING, GLINT, OVERLAY,
TRANSLUCENT` — no `INVERT`.

### Options

| | Scope | Effect |
| --- | --- | --- |
| A | Delete `LogicOp`, `RenderState.ColorLogicState`, `Shader#getColorLogic`, `RenderLayers.NO_COLOR_LOGIC`/`OR_REVERSE_COLOR_LOGIC`, the `CompositeRenderState` component | ~100 files across all version dirs (mostly one-line `getColorLogic()` overrides + `toPlatformLogicOp` + `setColorLogicState`). Removes dead config; highlight stays broken. Every version dir must be edited, including ones excluded by `universal.devVersions`, or they break when re-enabled. |
| B | A **plus** add `BlendFunction.INVERT`, switch `Shaders.GUI_TEXT_HIGHLIGHT` to `ADDITIVE`, add a `GUI_INVERT` render layer, make `EditBox` do vanilla's two-pass fill | Removes the dead abstraction **and** fixes selection rendering on 26.2 and 1.17.1. Needs an `INVERT` mapping in every active `MinecraftConvertor#toPlatformBlendFunction`. |
| C | Leave as-is; just drop the `// See above: state.colorLogicState() has no 26.1+ equivalent.` comment in `*-api/v4903/.../MinecraftConvertor.java` | Zero risk. |

**Recommendation:** B if the edit box matters, otherwise C. A on its own buys little — the field
is ignored in every module except `v4325`/`v4556`, and deleting it there is a real behaviour
change, not just dead-code removal.

## Delete the dead reflective `MinecraftBlockItem.getPlacementState` helper

The static `getPlacementState(BlockItem, BlockPlaceContext)` helper in
`*-api/vNNNN/.../vanilla/core/MinecraftBlockItem.java` reflects its way to the method through two
hardcoded names, falling through to `throw new RuntimeException("Failed to invoke ...")`:

```java
refs.getClass().getDeclaredMethod("getPlacementState", BlockPlaceContext.class);  // official
refs.getClass().getDeclaredMethod("m_5965_",           BlockPlaceContext.class);  // Forge SRG
```

**It is dead** — `rg 'MinecraftBlockItem\.getPlacementState'` returns nothing. The live path is the
instance method, which calls `refs.getPlacementState(...)` directly and gets access declaratively:

- `fabric.accesswidener` — authored in named, **remapped at build time**
- `META-INF/accesstransformer.cfg` — authored in SRG by hand, official name only as a `#` comment

That is the correct mechanism, because AW/AT files are remapped per loader while string literals in
code never are (neither tiny-remapper nor ForgeGradle touch them).

It would also be wrong if it ever ran. The method has **three** names, and the fallback covers two:

| Namespace | Name | Applies to |
| --- | --- | --- |
| Mojang official | `getPlacementState` | source, dev env, NeoForge 1.20.2+ production |
| Forge SRG | `m_5965_` | older Forge production |
| Fabric intermediary | `method_7707` | **Fabric production — not covered** |

Confirmed from the remapped AW inside the published `fabric-api-0.2.0-1.21.3.jar`:
`accessible method net/minecraft/class_1747 method_7707 (Lnet/minecraft/class_1750;)Lnet/minecraft/class_2680;`

Scope: 45 files across `fabric-api`, `forge-api` and `neoforge-api` (every `vNNNN`). Deleting the
helper also removes the only SRG string in the shipped Fabric/NeoForge jars, which currently makes
them look SRG-mapped when they are not.

## Follow-ups from the v4903 renderer review (not yet done)

- `MinecraftRenderer` allocates a `ModelBlockRenderer` in **both** constructors, including the
  `GuiGraphicsExtractor` one where it is never used, and a fresh one per frame. Vanilla builds one
  per `buildGroup` (`MovingBlockFeatureRenderer.java:30`). Make it lazy or cache it keyed on the
  ambient-occlusion option.
- The `lines` shader path is dead: `BlockRenderLayers.EF_LINES` has no callers, `Renderer#renderLine`
  has no callers, and `assets/universal/shaders/core/lines.{json,vsh}` only exists to keep
  `Shaders.LINES` compiling at registration time. Consider deleting the whole path instead of
  maintaining it.
