package dev.huskuraft.universal.vanilla.renderer;

import dev.huskuraft.universal.api.renderer.BufferSource;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.VertexBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ARGB;

public final class MinecraftGuiBufferSource implements BufferSource {

    private final GuiRenderState refs;
    private ScreenRectangle scissorArea;
    private int shaderColor = 0xffffffff;

    public MinecraftGuiBufferSource(GuiRenderState refs) {
        this.refs = refs;
    }

    @Override
    public GuiRenderState refs() {
        return refs;
    }

    @Override
    public VertexBuffer getBuffer(RenderLayer renderLayer) {
        var renderType = (RenderType) renderLayer.reference();
        var texture = renderLayer.texture();
        var textureSetup = texture == null
                ? TextureSetup.noTexture()
                : TextureSetup.singleTexture(Minecraft.getInstance().getTextureManager().getTexture(texture.<ResourceLocation>reference()).getTextureView());
        return new MinecraftGuiVertexBuffer(
                refs,
                // RenderType#pipeline() only arrived in 1.21.9; the field is widened instead.
                ((RenderType.CompositeRenderType) renderType).renderPipeline,
                textureSetup,
                texture != null,
                scissorArea,
                shaderColor
        );
    }

    public ScreenRectangle getScissorArea() {
        return scissorArea;
    }

    public void setScissorArea(ScreenRectangle scissorArea) {
        this.scissorArea = scissorArea;
    }

    public void setShaderColor(float red, float green, float blue, float alpha) {
        this.shaderColor = ARGB.colorFromFloat(alpha, red, green, blue);
    }

    public int getShaderColor() {
        return shaderColor;
    }

    @Override
    public void end() {
    }

}
