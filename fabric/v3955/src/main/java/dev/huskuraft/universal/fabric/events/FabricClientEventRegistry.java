package dev.huskuraft.universal.fabric.events;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.core.InteractionType;
import dev.huskuraft.universal.api.events.impl.ClientEventRegistry;
import dev.huskuraft.universal.api.events.lifecycle.ClientTick;
import dev.huskuraft.universal.api.input.InputKey;
import dev.huskuraft.universal.fabric.events.common.ClientRenderEvents;
import dev.huskuraft.universal.fabric.events.common.ClientShadersEvents;
import dev.huskuraft.universal.fabric.events.common.InteractionInputEvents;
import dev.huskuraft.universal.fabric.events.common.KeyboardInputEvents;
import dev.huskuraft.universal.fabric.events.common.PlatformLifecycleEvents;
import dev.huskuraft.universal.fabric.networking.FabricNetworking;
import dev.huskuraft.universal.vanilla.core.MinecraftConvertor;
import dev.huskuraft.universal.vanilla.platform.MinecraftClient;
import dev.huskuraft.universal.vanilla.renderer.MinecraftRenderer;
import dev.huskuraft.universal.vanilla.renderer.MinecraftShader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.server.packs.resources.ResourceProvider;

@AutoService(ClientEventRegistry.class)
public class FabricClientEventRegistry extends ClientEventRegistry {

    public FabricClientEventRegistry() {
        PlatformLifecycleEvents.CLIENT_START.register(() -> {
            getClientStartEvent().invoker().onClientStart(new MinecraftClient(Minecraft.getInstance()));
            getRegisterNetworkEvent().invoker().onRegisterNetwork(FabricNetworking::register);

            getRegisterKeysEvent().invoker().onRegisterKeys(key1 -> {
                KeyBindingHelper.registerKeyBinding(key1.getKeyBinding().reference());
            });
        });

        ClientShadersEvents.REGISTER.register((provider, sink) -> {
            getRegisterShaderEvent().invoker().onRegisterShader((shader, consumer) -> {sink.register(new ShaderInstance((ResourceProvider) resourceLocation -> {
                if (resourceLocation.getPath().equals("shaders/core/" + shader.getId().getPath() + ".json")) {
                    return provider.getResource(shader.getResourceFilePath().reference());
                }
                if (resourceLocation.getPath().equals("shaders/core/" + shader.getId().getPath() + ".vsh")) {
                    return provider.getResource(shader.getVertexShaderFilePath().reference());
                }
                if (resourceLocation.getPath().equals("shaders/core/" + shader.getId().getPath() + ".fsh")) {
                    return provider.getResource(shader.getFragmentShaderFilePath().reference());
                }
                return provider.getResource(resourceLocation);
            }, shader.getId().getPath(), MinecraftConvertor.toPlatformVertexFormat(shader.getVertexFormat())), shaderInstance -> consumer.accept(new MinecraftShader(shaderInstance)));});
        });

        ClientTickEvents.START_CLIENT_TICK.register(minecraft -> {
            getClientTickEvent().invoker().onClientTick(new MinecraftClient(minecraft), ClientTick.Phase.START);
        });

        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            getClientTickEvent().invoker().onClientTick(new MinecraftClient(minecraft), ClientTick.Phase.END);
        });

        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            getRenderWorldEvent().invoker().onRenderWorld(new MinecraftRenderer(context.matrixStack()), context.tickCounter().getGameTimeDeltaPartialTick(false));
        });

        ClientRenderEvents.GUI.register((guiGraphics, f) -> {
            getRenderGuiEvent().invoker().onRenderGui(new MinecraftRenderer(guiGraphics.pose()), f);
        });

        KeyboardInputEvents.KEY_INPUT.register((key, scanCode, action, modifiers) -> {
            getKeyInputEvent().invoker().onKeyInput(new InputKey(key, scanCode, action, modifiers));
        });

        InteractionInputEvents.ATTACK.register((player, hand) -> {
            var interactionHand = MinecraftConvertor.fromPlatformInteractionHand(hand);
            return interactionHand != null && getInteractionInputEvent().invoker().onInteractionInput(InteractionType.ATTACK, interactionHand).interruptsFurtherEvaluation();
        });

        InteractionInputEvents.USE_ITEM.register((player, hand) -> {
            var interactionHand = MinecraftConvertor.fromPlatformInteractionHand(hand);
            return interactionHand != null && getInteractionInputEvent().invoker().onInteractionInput(InteractionType.USE_ITEM, interactionHand).interruptsFurtherEvaluation();
        });

    }

}
