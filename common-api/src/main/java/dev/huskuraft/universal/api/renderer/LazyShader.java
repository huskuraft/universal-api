package dev.huskuraft.universal.api.renderer;

import java.io.IOException;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.events.render.RegisterShader;
import dev.huskuraft.universal.api.renderer.programs.RenderState;

public class LazyShader implements Shader {

    private final ResourceLocation location;
    private final VertexFormat vertexFormat;
    private final VertexFormat.Mode vertexFormatMode;
    private final RenderState.TransparencyState.Type transparencyState;
    private Shader reference;

    public LazyShader(ResourceLocation location, VertexFormat vertexFormat, VertexFormat.Mode vertexFormatMode, RenderState.TransparencyState.Type transparencyState) {
        this.location = location;
        this.vertexFormat = vertexFormat;
        this.vertexFormatMode = vertexFormatMode;
        this.transparencyState = transparencyState;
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
    public RenderState.TransparencyState.Type getTransparencyState() {
        return transparencyState;
    }

    @Override
    public void register(RegisterShader.ShadersSink sink) {
        try {
            sink.register(this,  shader -> this.reference = shader);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Uniform getUniform(String param) {
        return reference.getUniform(param);
    }

}
