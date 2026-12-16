package dev.huskuraft.universal.api.renderer.programs;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.platform.PlatformReference;
import dev.huskuraft.universal.api.renderer.BlendFunction;
import dev.huskuraft.universal.api.renderer.DepthTestFunction;
import dev.huskuraft.universal.api.renderer.LayeringType;
import dev.huskuraft.universal.api.renderer.LogicOp;
import dev.huskuraft.universal.api.renderer.OutputTarget;
import dev.huskuraft.universal.api.renderer.RenderLayers;
import dev.huskuraft.universal.api.renderer.RenderStateFactory;
import dev.huskuraft.universal.api.renderer.Shader;

public interface RenderState {

    static CompositeBuilder builder() {
        return new CompositeBuilder.Default();
    }

    abstract class CompositeBuilder extends RenderLayers {

        public abstract CompositeBuilder setTextureState(TextureState state);

        public abstract CompositeBuilder setShaderState(ShaderState state);

        public abstract CompositeBuilder setTransparencyState(TransparencyState state);

        public abstract CompositeBuilder setDepthTestState(DepthTestState state);

        public abstract CompositeBuilder setCullState(CullState state);

        public abstract CompositeBuilder setLightmapState(LightmapState state);

        public abstract CompositeBuilder setOverlayState(OverlayState state);

        public abstract CompositeBuilder setLayeringState(LayeringState state);

        public abstract CompositeBuilder setOutputState(OutputState state);

        public abstract CompositeBuilder setTexturingState(TexturingState state);

        public abstract CompositeBuilder setWriteMaskState(WriteMaskState state);

        public abstract CompositeBuilder setLineState(LineState state);

        public abstract CompositeBuilder setColorLogicState(ColorLogicState state);

        public abstract CompositeBuilder setTintState(TintState state);

        public abstract CompositeRenderState create(boolean affectOutline);


        private static class Default extends CompositeBuilder {

            private TextureState textureState = RenderLayers.NO_TEXTURE; // RenderStateShard.NO_TEXTURE;
            private ShaderState shaderState = RenderLayers.NO_SHADER_STATE; // RenderStateShard.NO_SHADER;
            private TransparencyState transparencyState = RenderLayers.NO_TRANSPARENCY; // RenderStateShard.NO_TRANSPARENCY;
            private DepthTestState depthTestState = RenderLayers.LEQUAL_DEPTH_TEST; // RenderStateShard.LEQUAL_DEPTH_TEST;
            private CullState cullState = RenderLayers.CULL; // RenderStateShard.CULL;
            private LightmapState lightmapState = RenderLayers.NO_LIGHTMAP; // RenderStateShard.NO_LIGHTMAP;
            private OverlayState overlayState = RenderLayers.NO_OVERLAY; // RenderStateShard.NO_OVERLAY;
            private LayeringState layeringState = RenderLayers.NO_LAYERING; // RenderStateShard.NO_LAYERING;
            private OutputState outputState = RenderLayers.NO_TARGET; // RenderStateShard.MAIN_TARGET;
            private TexturingState texturingState = RenderLayers.NO_TEXTURING; // RenderStateShard.DEFAULT_TEXTURING;
            private WriteMaskState writeMaskState = RenderLayers.COLOR_DEPTH_WRITE;
            private LineState lineState = RenderLayers.DEFAULT_WIDTH; // RenderStateShard.DEFAULT_LINE;
            private ColorLogicState colorLogicState = RenderLayers.NO_COLOR_LOGIC; // RenderStateShard.NO_COLOR_LOGIC;
            private TintState tintState = RenderLayers.NO_TINT;


            @Override
            public CompositeBuilder setTextureState(TextureState state) {
                this.textureState = state;
                return this;
            }

            @Override
            public CompositeBuilder setShaderState(ShaderState state) {
                this.shaderState = state;
                return this;
            }

            @Override
            public CompositeBuilder setTransparencyState(TransparencyState state) {
                this.transparencyState = state;
                return this;
            }

            @Override
            public CompositeBuilder setDepthTestState(DepthTestState state) {
                this.depthTestState = state;
                return this;
            }

            @Override
            public CompositeBuilder setCullState(CullState state) {
                this.cullState = state;
                return this;
            }

            @Override
            public CompositeBuilder setLightmapState(LightmapState state) {
                this.lightmapState = state;
                return this;
            }

            @Override
            public CompositeBuilder setOverlayState(OverlayState state) {
                this.overlayState = state;
                return this;
            }

            @Override
            public CompositeBuilder setLayeringState(LayeringState state) {
                this.layeringState = state;
                return this;
            }

            @Override
            public CompositeBuilder setOutputState(OutputState state) {
                this.outputState = state;
                return this;
            }

            @Override
            public CompositeBuilder setTexturingState(TexturingState state) {
                this.texturingState = state;
                return this;
            }

            @Override
            public CompositeBuilder setWriteMaskState(WriteMaskState state) {
                this.writeMaskState = state;
                return this;
            }

            @Override
            public CompositeBuilder setLineState(LineState state) {
                this.lineState = state;
                return this;
            }

            @Override
            public CompositeBuilder setColorLogicState(ColorLogicState state) {
                this.colorLogicState = state;
                return this;
            }

            @Override
            public CompositeBuilder setTintState(TintState state) {
                this.tintState = state;
                return this;
            }

            @Override
            public CompositeRenderState create(boolean affectOutline) {
                return new CompositeRenderState(textureState, shaderState, transparencyState, depthTestState, cullState, lightmapState, overlayState, layeringState, outputState, texturingState, writeMaskState, lineState, colorLogicState, tintState, affectOutline);
            }
        }
    }

    record TextureState(String name, ResourceLocation location, boolean blur, boolean mipmap) implements RenderState {


        public static TextureState create(String name, ResourceLocation location, boolean blur, boolean mipmap) {
            return new TextureState(name, location, blur, mipmap);
        }
    }

    record TransparencyState(String name, BlendFunction type) implements RenderState {

        public static TransparencyState create(String name, BlendFunction type) {
            return new TransparencyState(name, type);
        }
    }

    record ShaderState(String name, Shader shader) implements RenderState {

        public static ShaderState create(String name, Shader shader) {
            return new ShaderState(name, shader);
        }

    }

    record DepthTestState(String name, DepthTestFunction function) implements RenderState {

        public static DepthTestState create(String name, DepthTestFunction function) {
            return new DepthTestState(name, function);
        }
    }

    record CullState(String name, boolean cull) implements RenderState {

        public static CullState create(String name, boolean cull) {
            return new CullState(name, cull);
        }
    }

    record LightmapState(String name, boolean lightmap) implements RenderState {

        public static LightmapState create(String name, boolean lightmap) {
            return new LightmapState(name, lightmap);
        }
    }

    record OverlayState(String name, boolean overlay) implements RenderState {

        public static OverlayState create(String name, boolean overlay) {
            return new OverlayState(name, overlay);
        }
    }

    record LayeringState(String name, LayeringType type) implements RenderState {

        public static LayeringState create(String name, LayeringType type) {
            return new LayeringState(name, type);
        }
    }

    record OutputState(String name, OutputTarget target) implements RenderState {

        public static OutputState create(String name, OutputTarget target) {
            return new OutputState(name, target);
        }
    }

    record TexturingState(String name, Runnable setupState, Runnable clearState) implements RenderState {

        public static TexturingState create(String name, Runnable setupState, Runnable clearState) {
            return new TexturingState(name, setupState, clearState);
        }
    }

    record OffsetTexturingState(String name, float offsetX, float offsetY) implements RenderState {

        public static OffsetTexturingState create(String name, float offsetX, float offsetY) {
            return new OffsetTexturingState(name, offsetX, offsetY);
        }
    }

    record WriteMaskState(String name, boolean writeColor, boolean writeDepth) implements RenderState {

        public static WriteMaskState create(String name, boolean writeColor, boolean writeDepth) {
            return new WriteMaskState(name, writeColor, writeDepth);
        }
    }

    record LineState(String name, Double width) implements RenderState {

        public static LineState create(String name, Double width) {
            return new LineState(name, width);
        }
    }

    record ColorLogicState(String name, LogicOp op) implements RenderState {

        public static ColorLogicState create(String name, LogicOp op) {
            return new ColorLogicState(name, op);
        }
    }

    // an ARGB colour every vertex colour of the layer is multiplied by
    record TintState(String name, int color) implements RenderState {

        public static TintState create(String name, int color) {
            return new TintState(name, color);
        }
    }

}
