package dev.huskuraft.universal.fabric.events;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.core.InteractionType;
import dev.huskuraft.universal.api.events.impl.ClientEventRegistry;
import dev.huskuraft.universal.api.events.lifecycle.ClientTick;
import dev.huskuraft.universal.api.input.InputKey;
import dev.huskuraft.universal.api.renderer.Shaders;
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
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;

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
//            getRegisterShaderEvent().register(Shaders.POSITION_TEX::register);
//            getRegisterShaderEvent().register(Shaders.POSITION_COLOR::register);
//            getRegisterShaderEvent().register(Shaders.SOLID::register);
//            getRegisterShaderEvent().register(Shaders.ENTITY_SOLID::register);
//            getRegisterShaderEvent().register(Shaders.ENTITY_TRANSLUCENT::register);
//            getRegisterShaderEvent().register(Shaders.LINES::register);
//            getRegisterShaderEvent().register(Shaders.GUI::register);
//            getRegisterShaderEvent().register(Shaders.GUI_OVERLAY::register);
//            getRegisterShaderEvent().register(Shaders.GUI_TEXT_HIGHLIGHT::register);
            getRegisterShaderEvent().register(Shaders.TINTED_OUTLINE::register);
            getRegisterShaderEvent().invoker().onRegisterShader((shader, consumer) -> sink.register(new ShaderProgram(shader.getVertexShader().reference(), MinecraftConvertor.toPlatformVertexFormat(shader.getVertexFormat()), new ShaderDefines(shader.getShaderDefines().values(), shader.getShaderDefines().flags())), shaderInstance -> consumer.accept(new MinecraftShader(shaderInstance))));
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
            return getInteractionInputEvent().invoker().onInteractionInput(InteractionType.ATTACK, MinecraftConvertor.fromPlatformInteractionHand(hand)).interruptsFurtherEvaluation();
        });

        InteractionInputEvents.USE_ITEM.register((player, hand) -> {
            return getInteractionInputEvent().invoker().onInteractionInput(InteractionType.USE_ITEM, MinecraftConvertor.fromPlatformInteractionHand(hand)).interruptsFurtherEvaluation();
        });

    }

}
