package dev.huskuraft.universal.vanilla.renderer;

import dev.huskuraft.universal.api.renderer.Shader;
import dev.huskuraft.universal.api.renderer.ShaderPacks;
import dev.huskuraft.universal.api.renderer.Shaders;
import net.minecraft.client.renderer.CoreShaders;
import net.minecraft.client.renderer.ShaderProgram;

// the API's layers draw with vanilla's shaders, keeping their own depth, blend and cull states, with
// -Duniversal.builtInShaders=true or while a shader pack is in use: Iris (and Oculus) only shows what it draws with
// the pack's programs, and up to 1.21.4 it swaps vanilla's shaders for them
final class MinecraftBuiltInShaders {

    private MinecraftBuiltInShaders() {
    }

    static ShaderProgram getShader(Shader shader) {
        var vanilla = Shaders.isBuiltIn() || ShaderPacks.isInUse() ? getVanillaShader(shader) : null;
        return vanilla != null ? vanilla : (ShaderProgram) shader.reference();
    }

    private static ShaderProgram getVanillaShader(Shader shader) {
        if (shader == Shaders.POSITION_TEX) {
            return CoreShaders.POSITION_TEX_COLOR;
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
        return null;
    }

}
