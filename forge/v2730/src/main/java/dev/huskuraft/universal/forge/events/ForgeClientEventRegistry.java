package dev.huskuraft.universal.forge.events;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.core.InteractionType;
import dev.huskuraft.universal.api.events.impl.ClientEventRegistry;
import dev.huskuraft.universal.api.events.lifecycle.ClientTick;
import dev.huskuraft.universal.api.input.InputKey;
import dev.huskuraft.universal.forge.networking.ForgeNetworking;
import dev.huskuraft.universal.vanilla.core.MinecraftConvertor;
import dev.huskuraft.universal.vanilla.platform.MinecraftClient;
import dev.huskuraft.universal.vanilla.renderer.MinecraftRenderer;
import dev.huskuraft.universal.vanilla.renderer.MinecraftShader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fmlclient.registry.ClientRegistry;

@AutoService(ClientEventRegistry.class)
public class ForgeClientEventRegistry extends ClientEventRegistry {

    public ForgeClientEventRegistry() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::onClientSetup);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::onReloadShader);

        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onClientSetup(FMLClientSetupEvent event) {
        getClientStartEvent().invoker().onClientStart(new MinecraftClient(Minecraft.getInstance()));
        getRegisterNetworkEvent().invoker().onRegisterNetwork(ForgeNetworking::register);
        getRegisterKeysEvent().invoker().onRegisterKeys(key -> {
            ClientRegistry.registerKeyBinding(key.getKeyBinding().reference());
        });
    }

    @SubscribeEvent
    public void onReloadShader(RegisterShadersEvent event) {
        getRegisterShaderEvent().invoker().onRegisterShader((shader, consumer) -> event.registerShader(new ShaderInstance((ResourceProvider) resourceLocation -> {
            if (resourceLocation.getPath().equals("shaders/core/" + shader.getId().getPath() + ".json")) {
                return event.getResourceManager().getResource(shader.getResourceFilePath().reference());
            }
            if (resourceLocation.getPath().equals("shaders/core/" + shader.getId().getPath() + ".vsh")) {
                return event.getResourceManager().getResource(shader.getVertexShaderFilePath().reference());
            }
            if (resourceLocation.getPath().equals("shaders/core/" + shader.getId().getPath() + ".fsh")) {
                return event.getResourceManager().getResource(shader.getFragmentShaderFilePath().reference());
            }
            return event.getResourceManager().getResource(resourceLocation);
        }, shader.getId().getPath(), MinecraftConvertor.toPlatformVertexFormat(shader.getVertexFormat())), shaderInstance -> consumer.accept(new MinecraftShader(shaderInstance))));
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        getClientTickEvent().invoker().onClientTick(new MinecraftClient(Minecraft.getInstance()), switch (event.phase) {
            case START -> ClientTick.Phase.START;
            case END -> ClientTick.Phase.END;
        });
    }

    @SubscribeEvent
    public void onRenderLevelStage(RenderWorldLastEvent event) {
        getRenderWorldEvent().invoker().onRenderWorld(new MinecraftRenderer(event.getMatrixStack()), event.getPartialTicks());
        // RenderWorldLastEvent fires after vanilla's last flush of the frame, so whatever layer was drawn last
        // would wait in the buffer for the next frame and be drawn with its state, i.e. lost.
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
    }

    @SubscribeEvent
    public void onRenderGameOverlay(RenderGameOverlayEvent event) {
        getRenderGuiEvent().invoker().onRenderGui(new MinecraftRenderer(event.getMatrixStack()), event.getPartialTicks());
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        getKeyInputEvent().invoker().onKeyInput(new InputKey(event.getKey(), event.getScanCode(), event.getAction(), event.getModifiers()));
    }

    @SubscribeEvent
    public void onClickInput(InputEvent.ClickInputEvent event) {
        var type = event.isAttack() ? InteractionType.ATTACK : event.isUseItem() ? InteractionType.USE_ITEM : InteractionType.UNKNOWN;
        var hand = MinecraftConvertor.fromPlatformInteractionHand(event.getHand());
        if (hand == null) {
            return; // a hand another mod added; leave it to vanilla
        }
        if (getInteractionInputEvent().invoker().onInteractionInput(type, hand).interruptsFurtherEvaluation()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

}
