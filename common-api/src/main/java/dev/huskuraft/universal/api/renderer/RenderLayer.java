package dev.huskuraft.universal.api.renderer;

import javax.annotation.Nullable;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.platform.PlatformReference;
import dev.huskuraft.universal.api.renderer.programs.CompositeRenderState;

public interface RenderLayer extends PlatformReference {

    static RenderLayer createComposite(String name, VertexFormat vertexFormat, VertexFormat.Mode vertexMode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, CompositeRenderState state) {
        return RenderStateFactory.getInstance().createCompositeRenderLayer(name, vertexFormat, vertexMode, bufferSize, affectsCrumbling, sortOnUpload, state);
    }

    static RenderLayer createComposite(String name, VertexFormat vertexFormat, VertexFormat.Mode vertexMode, int bufferSize, CompositeRenderState state) {
        return RenderStateFactory.getInstance().createCompositeRenderLayer(name, vertexFormat, vertexMode, bufferSize, false, false, state);
    }

    @Nullable
    default ResourceLocation texture() {
        return null;
    }
}
