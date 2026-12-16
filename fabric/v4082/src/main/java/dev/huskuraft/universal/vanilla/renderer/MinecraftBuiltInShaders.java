package dev.huskuraft.universal.vanilla.renderer;

import dev.huskuraft.universal.api.renderer.Shader;
import dev.huskuraft.universal.api.renderer.Shaders;
import net.minecraft.client.renderer.CoreShaders;
import net.minecraft.client.renderer.ShaderProgram;

// the API's layers draw with vanilla's shaders, which shader packs know how to replace
final class MinecraftBuiltInShaders {

    private MinecraftBuiltInShaders() {
    }

    static ShaderProgram getShader(Shader shader) {
        if (shader == Shaders.POSITION_TEX) {
            return CoreShaders.POSITION_TEX;
        }
        if (shader == Shaders.POSITION_COLOR || shader == Shaders.GUI || shader == Shaders.GUI_OVERLAY || shader == Shaders.GUI_TEXT_HIGHLIGHT) {
            return CoreShaders.POSITION_COLOR;
        }
        if (shader == Shaders.SOLID) {
            return CoreShaders.RENDERTYPE_SOLID;
        }
        if (shader == Shaders.ENTITY_SOLID) {
            return CoreShaders.RENDERTYPE_ENTITY_SOLID;
        }
        if (shader == Shaders.ENTITY_TRANSLUCENT) {
            return CoreShaders.RENDERTYPE_ENTITY_TRANSLUCENT;
        }
        if (shader == Shaders.TINTED_OUTLINE) {
            return CoreShaders.RENDERTYPE_CUTOUT;
        }
        if (shader == Shaders.LINES) {
            return CoreShaders.RENDERTYPE_LINES;
        }
        return null;
    }

}
