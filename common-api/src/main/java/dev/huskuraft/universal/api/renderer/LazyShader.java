package dev.huskuraft.universal.api.renderer;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.events.render.RegisterShader;

public class LazyShader implements Shader {

    private final ResourceLocation location;
    private final ResourceLocation vertexShader;
    private final ResourceLocation fragmentShader;
    private final VertexFormat vertexFormat;
    private final VertexFormat.Mode vertexFormatMode;
    private final BlendFunction transparencyState;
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
    private final List<String> samplers;
    private final List<UniformDescription> uniforms;
    private final ShaderDefines shaderDefines;
    private Shader reference;

    private LazyShader(ResourceLocation location, ResourceLocation vertexShader, ResourceLocation fragmentShader, VertexFormat vertexFormat, VertexFormat.Mode vertexFormatMode, BlendFunction transparencyState,
                       DepthTestFunction depthTestFunction, PolygonMode polygonMode,
                       Boolean cull, BlendFunction blendFunction, Boolean writeColor, Boolean writeAlpha, Boolean writeDepth,
                       LogicOp colorLogic, float depthBiasScaleFactor, float depthBiasConstant, List<String> samplers, List<UniformDescription> uniforms, ShaderDefines shaderDefines) {
        this.location = location;
        this.vertexShader = vertexShader;
        this.fragmentShader = fragmentShader;
        this.vertexFormat = vertexFormat;
        this.vertexFormatMode = vertexFormatMode;
        this.transparencyState = transparencyState;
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
        this.samplers = samplers != null ? List.copyOf(samplers) : List.of();
        this.uniforms = uniforms != null ? List.copyOf(uniforms) : List.of();
        this.shaderDefines = shaderDefines != null ? shaderDefines : new ShaderDefines(Map.of(), Set.of());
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

    @Override
    public List<String> getSamplers() {
        return samplers;
    }

    @Override
    public List<UniformDescription> getUniforms() {
        return uniforms;
    }

    @Override
    public ShaderDefines getShaderDefines() {
        return shaderDefines;
    }

    public static class Builder implements Shader.Builder {

        private Optional<ResourceLocation> location = Optional.empty();
        private Optional<ResourceLocation> vertexShader = Optional.empty();
        private Optional<ResourceLocation> fragmentShader = Optional.empty();
        private Optional<DepthTestFunction> depthTestFunction = Optional.empty();
        private Optional<PolygonMode> polygonMode = Optional.empty();
        private Optional<Boolean> cull = Optional.empty();
        private Optional<BlendFunction> blendFunction = Optional.empty();
        private Optional<Boolean> writeColor = Optional.empty();
        private Optional<Boolean> writeAlpha = Optional.empty();
        private Optional<Boolean> writeDepth = Optional.empty();
        private Optional<LogicOp> colorLogic = Optional.empty();
        private Optional<VertexFormat> vertexFormat = Optional.empty();
        private Optional<VertexFormat.Mode> vertexFormatMode = Optional.empty();
        private float depthBiasScaleFactor;
        private float depthBiasConstant;
        private Optional<List<String>> samplers = Optional.empty();
        private Optional<List<UniformDescription>> uniforms = Optional.empty();
        private final Map<String, String> shaderDefineValues = new HashMap<>();
        private final Set<String> shaderDefineFlags = new HashSet<>();

        public Builder() {
        }

        @Override
        public Builder withLocation(ResourceLocation resourceLocation) {
            this.location = Optional.of(resourceLocation);
            return this;
        }

        @Override
        public Builder withVertexShader(ResourceLocation resourceLocation) {
            this.vertexShader = Optional.of(resourceLocation);
            return this;
        }

        @Override
        public Builder withFragmentShader(ResourceLocation resourceLocation) {
            this.fragmentShader = Optional.of(resourceLocation);
            return this;
        }

        @Override
        public Builder withShaderDefine(String string) {
            this.shaderDefineFlags.add(string);
            return this;
        }

        @Override
        public Builder withShaderDefine(String string, int i) {
            this.shaderDefineValues.put(string, String.valueOf(i));
            return this;
        }

        @Override
        public Builder withShaderDefine(String string, float f) {
            this.shaderDefineValues.put(string, String.valueOf(f));
            return this;
        }

        @Override
        public Builder withSampler(String string) {
            if (this.samplers.isEmpty()) {
                this.samplers = Optional.of(new ArrayList<>());
            }
            this.samplers.get().add(string);
            return this;
        }

        @Override
        public Builder withUniform(String string, UniformType uniformType) {
            if (this.uniforms.isEmpty()) {
                this.uniforms = Optional.of(new ArrayList<>());
            }
            this.uniforms.get().add(new UniformDescription(string, uniformType));
            return this;
        }

        @Override
        public Builder withDepthTestFunction(DepthTestFunction depthTestFunction) {
            this.depthTestFunction = Optional.of(depthTestFunction);
            return this;
        }

        @Override
        public Builder withPolygonMode(PolygonMode polygonMode) {
            this.polygonMode = Optional.of(polygonMode);
            return this;
        }

        @Override
        public Builder withCull(boolean bl) {
            this.cull = Optional.of(bl);
            return this;
        }

        @Override
        public Builder withBlend(BlendFunction blendFunction) {
            this.blendFunction = Optional.of(blendFunction);
            return this;
        }

        @Override
        public Builder withoutBlend() {
            this.blendFunction = Optional.empty();
            return this;
        }

        @Override
        public Builder withColorWrite(boolean bl) {
            this.writeColor = Optional.of(bl);
            this.writeAlpha = Optional.of(bl);
            return this;
        }

        @Override
        public Builder withColorWrite(boolean bl, boolean bl2) {
            this.writeColor = Optional.of(bl);
            this.writeAlpha = Optional.of(bl2);
            return this;
        }

        @Override
        public Builder withDepthWrite(boolean bl) {
            this.writeDepth = Optional.of(bl);
            return this;
        }

        @Override
        public Builder withColorLogic(LogicOp logicOp) {
            this.colorLogic = Optional.of(logicOp);
            return this;
        }

        @Override
        public Builder withVertexFormat(VertexFormat vertexFormat, VertexFormat.Mode mode) {
            this.vertexFormat = Optional.of(vertexFormat);
            this.vertexFormatMode = Optional.of(mode);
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
            if (this.location.isEmpty()) {
                throw new IllegalStateException("Missing location");
            } else if (this.vertexShader.isEmpty()) {
                throw new IllegalStateException("Missing vertex shader");
            } else if (this.fragmentShader.isEmpty()) {
                throw new IllegalStateException("Missing fragment shader");
            } else if (this.vertexFormat.isEmpty()) {
                throw new IllegalStateException("Missing vertex buffer format");
            } else if (this.vertexFormatMode.isEmpty()) {
                throw new IllegalStateException("Missing vertex mode");
            } else {
                return new LazyShader(
                        this.location.get(),
                        this.vertexShader.get(),
                        this.fragmentShader.get(),
                        this.vertexFormat.get(),
                        this.vertexFormatMode.get(),
                        this.blendFunction.orElse(BlendFunction.NO),
                        this.depthTestFunction.orElse(DepthTestFunction.GL_LEQUAL),
                        this.polygonMode.orElse(PolygonMode.FILL),
                        this.cull.orElse(true),
                        this.blendFunction.orElse(BlendFunction.NO),
                        this.writeColor.orElse(true),
                        this.writeAlpha.orElse(true),
                        this.writeDepth.orElse(true),
                        this.colorLogic.orElse(LogicOp.NO_LOGIC),
                        this.depthBiasScaleFactor,
                        this.depthBiasConstant,
                        this.samplers.map(ArrayList::new).orElse(new ArrayList<>()),
                        this.uniforms.orElse(Collections.emptyList()),
                        new ShaderDefines(Map.copyOf(shaderDefineValues), Set.copyOf(shaderDefineFlags))
                );
            }
        }

    }

}
