package dev.huskuraft.universal.api.events.render;


import java.io.IOException;
import java.util.function.Consumer;

import dev.huskuraft.universal.api.renderer.Shader;

public interface RegisterShader {

    void onRegisterShader(ShadersSink sink);

    @FunctionalInterface
    interface ShadersSink {
        void register(Shader shader, Consumer<Shader> consumer) throws IOException;
    }

}
