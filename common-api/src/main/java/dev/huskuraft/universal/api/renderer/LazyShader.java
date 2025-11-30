package dev.huskuraft.universal.api.renderer;

import java.io.IOException;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.events.render.RegisterShader;

public class LazyShader implements Shader {

    private final ResourceLocation location;
    private final VertexFormat vertexFormat;
    private final VertexFormat.Mode vertexFormatMode;
    private final BlendFunction transparencyState;
    private final ResourceLocation vertexShader;
    private final ResourceLocation fragmentShader;
    private final DepthTestFunction depthTestFunction;
    private final PolygonMode polygonMode;
    private final Boolean cull;
    private final BlendFunction blendFunction;
    private final Boolean writeColor;
    private final Boolean writeAlpha;
    private final Boolean writeDepth;
    private final LogicOp colorLogic;
    private final float depthBiasScaleFactor;
    private final float depthBiasConstant;
    private Shader reference;

    public LazyShader(ResourceLocation location, VertexFormat vertexFormat, VertexFormat.Mode vertexFormatMode, BlendFunction transparencyState) {
        this.location = location;
        this.vertexFormat = vertexFormat;
        this.vertexFormatMode = vertexFormatMode;
        this.transparencyState = transparencyState;
        this.vertexShader = null;
        this.fragmentShader = null;
        this.depthTestFunction = null;
        this.polygonMode = null;
        this.cull = null;
        this.blendFunction = null;
        this.writeColor = null;
        this.writeAlpha = null;
        this.writeDepth = null;
        this.colorLogic = null;
        this.depthBiasScaleFactor = 0.0f;
        this.depthBiasConstant = 0.0f;
    }

    private LazyShader(ResourceLocation location, VertexFormat vertexFormat, VertexFormat.Mode vertexFormatMode, BlendFunction transparencyState,
                       ResourceLocation vertexShader, ResourceLocation fragmentShader, DepthTestFunction depthTestFunction, PolygonMode polygonMode,
                       Boolean cull, BlendFunction blendFunction, Boolean writeColor, Boolean writeAlpha, Boolean writeDepth,
                       LogicOp colorLogic, float depthBiasScaleFactor, float depthBiasConstant) {
        this.location = location;
        this.vertexFormat = vertexFormat;
        this.vertexFormatMode = vertexFormatMode;
        this.transparencyState = transparencyState;
        this.vertexShader = vertexShader;
        this.fragmentShader = fragmentShader;
        this.depthTestFunction = depthTestFunction;
        this.polygonMode = polygonMode;
        this.cull = cull;
        this.blendFunction = blendFunction;
        this.writeColor = writeColor;
        this.writeAlpha = writeAlpha;
        this.writeDepth = writeDepth;
        this.colorLogic = colorLogic;
        this.depthBiasScaleFactor = depthBiasScaleFactor;
        this.depthBiasConstant = depthBiasConstant;
    }

    @Override
    public Object refs() {
        return reference.refs();
    }

    @Override
    public ResourceLocation getResource() {
        return location;
    }

    @Override
    public VertexFormat getVertexFormat() {
        return vertexFormat;
    }

    @Override
    public VertexFormat.Mode getVertexFormatMode() {
        return vertexFormatMode;
    }

    @Override
    public BlendFunction getTransparencyState() {
        return transparencyState;
    }

    @Override
    public void register(RegisterShader.ShadersSink sink) {
        try {
            sink.register(this, shader -> this.reference = shader);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Uniform getUniform(String param) {
        return reference.getUniform(param);
    }

    @Override
    public ResourceLocation getLocation() {
        return location;
    }

    @Override
    public ResourceLocation getVertexShader() {
        return vertexShader;
    }

    @Override
    public ResourceLocation getFragmentShader() {
        return fragmentShader;
    }

    @Override
    public DepthTestFunction getDepthTestFunction() {
        return depthTestFunction;
    }

    @Override
    public PolygonMode getPolygonMode() {
        return polygonMode;
    }

    @Override
    public Boolean getCull() {
        return cull;
    }

    @Override
    public BlendFunction getBlendFunction() {
        return blendFunction;
    }

    @Override
    public Boolean getWriteColor() {
        return writeColor;
    }

    @Override
    public Boolean getWriteAlpha() {
        return writeAlpha;
    }

    @Override
    public Boolean getWriteDepth() {
        return writeDepth;
    }

    @Override
    public LogicOp getColorLogic() {
        return colorLogic;
    }

    @Override
    public float getDepthBiasScaleFactor() {
        return depthBiasScaleFactor;
    }

    @Override
    public float getDepthBiasConstant() {
        return depthBiasConstant;
    }

    public static class Builder implements Shader.Builder {

        private ResourceLocation location;
        private ResourceLocation fragmentShader;
        private ResourceLocation vertexShader;
        private DepthTestFunction depthTestFunction;
        private PolygonMode polygonMode;
        private Boolean cull;
        private BlendFunction blendFunction;
        private Boolean writeColor;
        private Boolean writeAlpha;
        private Boolean writeDepth;
        private LogicOp colorLogic;
        private VertexFormat vertexFormat;
        private VertexFormat.Mode vertexFormatMode;
        private float depthBiasScaleFactor;
        private float depthBiasConstant;

        public Builder() {
        }

        @Override
        public Builder withLocation(ResourceLocation resourceLocation) {
            this.location = resourceLocation;
            return this;
        }

        @Override
        public Builder withFragmentShader(ResourceLocation resourceLocation) {
            this.fragmentShader = resourceLocation;
            return this;
        }

        @Override
        public Builder withVertexShader(ResourceLocation resourceLocation) {
            this.vertexShader = resourceLocation;
            return this;
        }

        @Override
        public Builder withShaderDefine(String string) {
            // TODO: Implement shader defines
            return this;
        }

        @Override
        public Builder withShaderDefine(String string, int i) {
            // TODO: Implement shader defines
            return this;
        }

        @Override
        public Builder withShaderDefine(String string, float f) {
            // TODO: Implement shader defines
            return this;
        }

        @Override
        public Builder withSampler(String string) {
            // TODO: Implement samplers
            return this;
        }

        @Override
        public Builder withUniform(String string, UniformType uniformType) {
            // TODO: Implement uniforms
            return this;
        }

        @Override
        public Builder withDepthTestFunction(DepthTestFunction depthTestFunction) {
            this.depthTestFunction = depthTestFunction;
            return this;
        }

        @Override
        public Builder withPolygonMode(PolygonMode polygonMode) {
            this.polygonMode = polygonMode;
            return this;
        }

        @Override
        public Builder withCull(boolean bl) {
            this.cull = bl;
            return this;
        }

        @Override
        public Builder withBlend(BlendFunction blendFunction) {
            this.blendFunction = blendFunction;
            return this;
        }

        @Override
        public Builder withoutBlend() {
            this.blendFunction = null;
            return this;
        }

        @Override
        public Builder withColorWrite(boolean bl) {
            this.writeColor = bl;
            this.writeAlpha = bl;
            return this;
        }

        @Override
        public Builder withColorWrite(boolean bl, boolean bl2) {
            this.writeColor = bl;
            this.writeAlpha = bl2;
            return this;
        }

        @Override
        public Builder withDepthWrite(boolean bl) {
            this.writeDepth = bl;
            return this;
        }

        @Override
        public Builder withColorLogic(LogicOp logicOp) {
            this.colorLogic = logicOp;
            return this;
        }

        @Override
        public Builder withVertexFormat(VertexFormat vertexFormat, VertexFormat.Mode mode) {
            this.vertexFormat = vertexFormat;
            this.vertexFormatMode = mode;
            return this;
        }

        @Override
        public Builder withDepthBias(float f, float g) {
            this.depthBiasScaleFactor = f;
            this.depthBiasConstant = g;
            return this;
        }

        @Override
        public Shader build() {
            return new LazyShader(
                    location != null ? location : ResourceLocation.vanilla("unknown"),
                    vertexFormat != null ? vertexFormat : VertexFormats.POSITION,
                    vertexFormatMode != null ? vertexFormatMode : VertexFormats.Modes.QUADS,
                    BlendFunction.NO,
                    vertexShader,
                    fragmentShader,
                    depthTestFunction,
                    polygonMode,
                    cull,
                    blendFunction,
                    writeColor,
                    writeAlpha,
                    writeDepth,
                    colorLogic,
                    depthBiasScaleFactor,
                    depthBiasConstant
            );
        }
    }


    public interface UniformDescription {
        String name();

        UniformType type();
    }

}
