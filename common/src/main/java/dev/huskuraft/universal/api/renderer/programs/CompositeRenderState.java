package dev.huskuraft.universal.api.renderer.programs;

public record CompositeRenderState(
        RenderState.TextureState textureState,
        RenderState.ShaderState shaderState,
        RenderState.TransparencyState transparencyState,
        RenderState.DepthTestState depthTestState,
        RenderState.CullState cullState,
        RenderState.LightmapState lightmapState,
        RenderState.OverlayState overlayState,
        RenderState.LayeringState layeringState,
        RenderState.OutputState outputState,
        RenderState.TexturingState texturingState,
        RenderState.WriteMaskState writeMaskState,
        RenderState.LineState lineState,
        RenderState.ColorLogicState colorLogicState,
        RenderState.TintState tintState,
        boolean affectOutline
) implements RenderState {

}
