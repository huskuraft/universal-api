package dev.huskuraft.universal.vanilla.renderer;

import dev.huskuraft.universal.api.renderer.Shader;
import dev.huskuraft.universal.api.renderer.ShaderPacks;
import dev.huskuraft.universal.api.renderer.Shaders;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;

// the API's layers draw with vanilla's shaders, keeping their own depth, blend and cull states, with
// -Duniversal.builtInShaders=true or while a shader pack is in use: Iris (and Oculus) only shows what it draws with
// the pack's programs, and up to 1.21.4 it swaps vanilla's shaders for them
final class MinecraftBuiltInShaders {

    private MinecraftBuiltInShaders() {
    }

    static ShaderInstance getShader(Shader shader) {
        var vanilla = Shaders.isBuiltIn() || ShaderPacks.isInUse() ? getVanillaShader(shader) : null;
        return vanilla != null ? vanilla : (ShaderInstance) shader.reference();
    }

    private static ShaderInstance getVanillaShader(Shader shader) {
        if (shader == Shaders.POSITION_TEX) {
            return GameRenderer.getPositionTexColorShader();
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
        return null;
    }

}
