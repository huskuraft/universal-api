package dev.huskuraft.universal.vanilla.renderer;

import dev.huskuraft.universal.api.renderer.Shader;
import dev.huskuraft.universal.api.renderer.Shaders;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;

// the API's layers draw with vanilla's shaders, which shader packs know how to replace
final class MinecraftBuiltInShaders {

    private MinecraftBuiltInShaders() {
    }

    static ShaderInstance getShader(Shader shader) {
        if (shader == Shaders.POSITION_TEX) {
            return GameRenderer.getPositionTexShader();
        }
        if (shader == Shaders.POSITION_COLOR || shader == Shaders.GUI || shader == Shaders.GUI_OVERLAY || shader == Shaders.GUI_TEXT_HIGHLIGHT) {
            return GameRenderer.getPositionColorShader();
        }
        if (shader == Shaders.SOLID) {
            return GameRenderer.getRendertypeSolidShader();
        }
        if (shader == Shaders.ENTITY_SOLID) {
            return GameRenderer.getRendertypeEntitySolidShader();
        }
        if (shader == Shaders.ENTITY_TRANSLUCENT) {
            return GameRenderer.getRendertypeEntityTranslucentShader();
        }
        if (shader == Shaders.TINTED_OUTLINE) {
            return GameRenderer.getRendertypeCutoutShader();
        }
        if (shader == Shaders.LINES) {
            return GameRenderer.getRendertypeLinesShader();
        }
        return null;
    }

}
