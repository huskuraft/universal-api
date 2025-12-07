package dev.huskuraft.universal.api.renderer;

import java.io.IOException;
import java.util.List;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.events.render.RegisterShader;
import dev.huskuraft.universal.api.platform.PlatformReference;
import dev.huskuraft.universal.api.renderer.programs.RenderState;

public interface Shader extends PlatformReference {

    static Builder builder() {
        return new LazyShader.Builder();
    }

    ResourceLocation getResource();

    ResourceLocation getVertexShader();

    ResourceLocation getFragmentShader();

    default ResourceLocation getResourceFilePath() {
        return ResourceLocation.of(getVertexShader().getNamespace(), "shaders/" + getVertexShader().getPath() + ".json");
    }

    default ResourceLocation getVertexShaderFilePath() {
        return ResourceLocation.of(getVertexShader().getNamespace(), "shaders/" + getVertexShader().getPath() + ".vsh");
    }

    default ResourceLocation getFragmentShaderFilePath() {
        return ResourceLocation.of(getFragmentShader().getNamespace(), "shaders/" + getFragmentShader().getPath() + ".fsh");
    }


    VertexFormat getVertexFormat();

    default VertexFormat.Mode getVertexFormatMode() {
        return null;
    }

    default BlendFunction getTransparencyState() {
        return null;
    }

    ResourceLocation getLocation();

    DepthTestFunction getDepthTestFunction();

    PolygonMode getPolygonMode();

    Boolean getCull();

    BlendFunction getBlendFunction();

    Boolean getWriteColor();

    Boolean getWriteAlpha();

    Boolean getWriteDepth();

    LogicOp getColorLogic();

    float getDepthBiasScaleFactor();

    float getDepthBiasConstant();

    List<String> getSamplers();

    List<UniformDescription> getUniforms();

    ShaderDefines getShaderDefines();

    default void register(RegisterShader.ShadersSink sink) {
        try {
            sink.register(this,  shader -> {
            });
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    Uniform getUniform(String param);

    interface Builder {

        Builder withLocation(ResourceLocation resourceLocation);

        Builder withVertexShader(ResourceLocation resourceLocation);

        Builder withFragmentShader(ResourceLocation resourceLocation);

        Builder withShaderDefine(String string);

        Builder withShaderDefine(String string, int i);

        Builder withShaderDefine(String string, float f);

        Builder withSampler(String string);

        Builder withUniform(String string, UniformType uniformType);

        Builder withDepthTestFunction(DepthTestFunction depthTestFunction);

        Builder withPolygonMode(PolygonMode polygonMode);

        Builder withCull(boolean bl);

        Builder withBlend(BlendFunction blendFunction);

        Builder withoutBlend();

        Builder withColorWrite(boolean bl);

        Builder withColorWrite(boolean bl, boolean bl2);

        Builder withDepthWrite(boolean bl);

        Builder withColorLogic(LogicOp logicOp);

        Builder withVertexFormat(VertexFormat vertexFormat, VertexFormat.Mode mode);

        Builder withDepthBias(float f, float g);

        Shader build();
    }

}
