package dev.huskuraft.universal.neoforge.events;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.core.InteractionType;
import dev.huskuraft.universal.api.events.impl.ClientEventRegistry;
import dev.huskuraft.universal.api.events.lifecycle.ClientTick;
import dev.huskuraft.universal.api.input.InputKey;
import dev.huskuraft.universal.neoforge.networking.NeoForgeNetworking;
import dev.huskuraft.universal.neoforge.platform.NeoForgeInitializer;
import dev.huskuraft.universal.vanilla.core.MinecraftConvertor;
import dev.huskuraft.universal.vanilla.input.MinecraftInputConvertor;
import dev.huskuraft.universal.vanilla.platform.MinecraftClient;
import dev.huskuraft.universal.vanilla.renderer.MinecraftLevelMeshes;
import dev.huskuraft.universal.vanilla.renderer.MinecraftRenderer;
import dev.huskuraft.universal.vanilla.renderer.MinecraftShader;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@AutoService(ClientEventRegistry.class)
public class NeoForgeClientEventRegistry extends ClientEventRegistry {

    public NeoForgeClientEventRegistry() {
        NeoForgeInitializer.EVENT_BUS.addListener(this::onClientSetup);
        NeoForgeInitializer.EVENT_BUS.addListener(this::onRegisterNetwork);
        NeoForgeInitializer.EVENT_BUS.addListener(this::onRegisterKeyMappings);
        NeoForgeInitializer.EVENT_BUS.addListener(this::onReloadShader);

        NeoForge.EVENT_BUS.register(this);
    }

    // ConfigureGpuDeviceEvent/enableLogicOp were removed in 26.1 along with colour logic ops.

    public void onClientSetup(FMLClientSetupEvent event) {
        getClientStartEvent().invoker().onClientStart(new MinecraftClient(Minecraft.getInstance()));
    }

    public void onRegisterNetwork(RegisterPayloadHandlersEvent event) {
        getRegisterNetworkEvent().invoker().onRegisterNetwork(NeoForgeNetworking::register);
    }

    public void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        getRegisterKeysEvent().invoker().onRegisterKeys(key -> {
            event.register(key.getKeyBinding().reference());
        });
    }

    // not registered: nothing draws with these pipelines, and 26.3 rejects a reload when one fails validation
    public void onReloadShader(RegisterRenderPipelinesEvent event) {
        getRegisterShaderEvent().invoker().onRegisterShader((shader, consumer) -> {
            consumer.accept(new MinecraftShader(MinecraftConvertor.toPlatformRenderPipeline(shader)));
        });
    }

    @SubscribeEvent
    public void onClientTickStart(ClientTickEvent.Pre event) {
        getClientTickEvent().invoker().onClientTick(new MinecraftClient(Minecraft.getInstance()), ClientTick.Phase.START);
    }

    // without Post, ClientTick.Phase.END never fired
    @SubscribeEvent
    public void onClientTickEnd(ClientTickEvent.Post event) {
        getClientTickEvent().invoker().onClientTick(new MinecraftClient(Minecraft.getInstance()), ClientTick.Phase.END);
    }

    // Since 26.1 level geometry is queued through a SubmitNodeCollector rather than drawn
    // immediately, so this replaces the old RenderLevelStageEvent hook.
    @SubscribeEvent
    public void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        MinecraftLevelMeshes.beginFrame();
        var renderer = new MinecraftRenderer(event.getPoseStack(), event.getSubmitNodeCollector());
        getRenderWorldEvent().invoker().onRenderWorld(
                renderer,
                Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }

    @SubscribeEvent
    public void onAfterTranslucentFeatures(RenderLevelStageEvent.AfterTranslucentFeatures event) {
        MinecraftLevelMeshes.draw(event.getRenderPass());
    }

    @SubscribeEvent
    public void onRenderGui(CustomizeGuiOverlayEvent.Chat event) {
        getRenderGuiEvent().invoker().onRenderGui(new MinecraftRenderer(event.getGuiGraphics()), event.getGuiGraphics().deltaTracker().getGameTimeDeltaPartialTick(false));
    }

    // Since 26.3 the event carries SDL values (scancode, keymod, REPEAT == -1); the API keeps GLFW's.
    @SubscribeEvent
    public void onKeyInput(InputEvent.Key event) {
        getKeyInputEvent().invoker().onKeyInput(new InputKey(
                MinecraftInputConvertor.fromPlatformKey(event.getKey()),
                event.getKey(),
                MinecraftInputConvertor.fromPlatformAction(event.getAction()),
                MinecraftInputConvertor.fromPlatformModifiers(event.getModifiers())));
    }

    @SubscribeEvent
    public void onInteractionInput(InputEvent.InteractionKeyMappingTriggered event) {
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
