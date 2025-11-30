package dev.huskuraft.universal.api.renderer;

import dev.huskuraft.universal.api.platform.PlatformLoader;
import dev.huskuraft.universal.api.renderer.programs.CompositeRenderState;
import dev.huskuraft.universal.api.renderer.programs.RenderState;

public interface RenderStateFactory {

    static RenderStateFactory getInstance() {
        return PlatformLoader.getSingleton();
    }

    RenderLayer createCompositeRenderLayer(String name, VertexFormat vertexFormat, VertexFormat.Mode vertexFormatMode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, CompositeRenderState state);
//
}
