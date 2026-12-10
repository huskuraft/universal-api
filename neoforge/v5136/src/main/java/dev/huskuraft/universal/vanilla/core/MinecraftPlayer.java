package dev.huskuraft.universal.vanilla.core;

import java.util.UUID;

import dev.huskuraft.universal.api.core.BlockInteraction;
import dev.huskuraft.universal.api.core.GameMode;
import dev.huskuraft.universal.api.core.InteractionHand;
import dev.huskuraft.universal.api.core.Inventory;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.PlayerProfile;
import dev.huskuraft.universal.api.core.Stat;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.math.Vector3d;
import dev.huskuraft.universal.api.platform.Client;
import dev.huskuraft.universal.api.platform.Server;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.universal.vanilla.platform.MinecraftClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.component.SwingAnimation;

public record MinecraftPlayer(net.minecraft.world.entity.player.Player refs) implements Player {

    public static Player ofNullable(net.minecraft.world.entity.player.Player refs) {
        if (refs == null) return null;
        return new MinecraftPlayer(refs);
    }

    @Override
    public UUID getId() {
        return refs.getUUID();
    }

    @Override
    public PlayerProfile getProfile() {
        return new MinecraftPlayerProfile(refs.getGameProfile());
    }

    @Override
    public Inventory getInventory() {
        return new MinecraftInventory(refs.getInventory());
    }

    @Override
    public boolean isDeadOrDying() {
        return refs.isDeadOrDying();
    }

    @Override
    public Client getClient() {
        return new MinecraftClient(Minecraft.getInstance());
    }

    @Override
    public Server getServer() {
        return new MinecraftServer(refs.level().getServer());
    }

    @Override
    public World getWorld() {
        return MinecraftWorld.ofNullable(refs.level());
    }

    @Override
    public Text getDisplayName() {
        return new MinecraftText(refs.getDisplayName());
    }

    @Override
    public Vector3d getPosition() {
        return MinecraftConvertor.fromPlatformVector3d(refs.position());
    }

    @Override
    public void drop(ItemStack itemStack, boolean dropAround, boolean includeThrowerName) {
        // 26.3's drop() lost the scatter flag and swings on the server, so this is 26.2's drop()
        var minecraftItemStack = itemStack.<net.minecraft.world.item.ItemStack>reference();
        if (minecraftItemStack.isEmpty()) {
            return;
        }
        if (refs.level().isClientSide()) {
            refs.swing(net.minecraft.world.InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            return;
        }
        var entity = refs.createItemStackToDrop(minecraftItemStack, dropAround, includeThrowerName);
        if (entity == null) {
            return;
        }
        refs.level().addFreshEntity(entity);
        if (includeThrowerName && refs instanceof ServerPlayer serverPlayer && !entity.getItem().isEmpty()) {
            serverPlayer.awardStat(Stats.ITEM_DROPPED.get(entity.getItem().getItem()), minecraftItemStack.getCount());
            serverPlayer.awardStat(Stats.DROP);
        }
    }

    @Override
    public void sendMessage(Text message, boolean actionBar) {
        // 26.1 split displayClientMessage(Component, boolean) into two dedicated methods.
        if (actionBar) {
            refs.sendOverlayMessage(message.reference());
        } else {
            refs.sendSystemMessage(message.reference());
        }
    }

    @Override
    public void swing(InteractionHand hand) {
        // 26.3 swings take an explicit animation, the held item's as vanilla's do
        var minecraftHand = MinecraftConvertor.toPlatformInteractionHand(hand);
        refs.swing(minecraftHand, refs.getItemInHand(minecraftHand).getInteractAnimation(), false);
    }

    @Override
    public GameMode getGameMode() {
        if (refs instanceof ServerPlayer serverPlayer) {
            return switch (serverPlayer.gameMode.getGameModeForPlayer()) {
                case SURVIVAL -> GameMode.SURVIVAL;
                case CREATIVE -> GameMode.CREATIVE;
                case ADVENTURE -> GameMode.ADVENTURE;
                case SPECTATOR -> GameMode.SPECTATOR;
            };
        }
        if (refs instanceof AbstractClientPlayer localPlayer) {
            return switch (localPlayer.getPlayerInfo().getGameMode()) {
                case SURVIVAL -> GameMode.SURVIVAL;
                case CREATIVE -> GameMode.CREATIVE;
                case ADVENTURE -> GameMode.ADVENTURE;
                case SPECTATOR -> GameMode.SPECTATOR;
            };
        }
        return null;
    }

    @Override
    public BlockInteraction raytrace(double maxDistance, float deltaTick, boolean includeFluids) {
        var interaction = MinecraftConvertor.fromPlatformInteraction(refs.pick(maxDistance, deltaTick, includeFluids));
        if (interaction == null || interaction instanceof BlockInteraction) {
            return (BlockInteraction) interaction;
        }
        // mods can make the pick hit an entity (effortless #233): report a block miss there
        var position = interaction.getPosition();
        var eye = getEyePosition();
        var facing = dev.huskuraft.universal.api.core.Direction.getNearest(eye.x() - position.x(), eye.y() - position.y(), eye.z() - position.z());
        return new BlockInteraction(position, facing, dev.huskuraft.universal.api.core.BlockPosition.at(position), false, true);
    }

    @Override
    public float getEyeHeight() {
        return refs.getEyeHeight();
    }

    @Override
    public void setPosition(Vector3d position) {
        refs.setPos(MinecraftConvertor.toPlatformVector3d(position));
    }

    @Override
    public float getXRot() {
        return refs.getXRot();
    }

    @Override
    public void setXRot(float xRot) {
        refs.setXRot(xRot);
    }

    @Override
    public float getYRot() {
        return refs.getYRot();
    }

    @Override
    public void setYRot(float yRot) {
        refs.setYRot(yRot);
    }

    @Override
    public void awardStat(Stat<?> stat, int increment) {
        refs.awardStat((net.minecraft.stats.Stat<?>) stat.reference(), increment);
    }

    @Override
    public void resetStat(Stat<?> stat) {
        refs.resetStat(stat.reference());
    }

    @Override
    public double getBlockReach() {
        return refs.blockInteractionRange();
    }

    @Override
    public void pickUpItems(double distance) {
        if (getWorld().isClient() || refs.isSpectator() || refs.isDeadOrDying()) {
            return;
        }
        var level = (net.minecraft.world.level.Level) getWorld().reference();
        for (var itemEntity : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, refs.getBoundingBox().inflate(distance, distance / 2, distance))) {
            itemEntity.playerTouch(refs);
        }
    }

    @Override
    public boolean canUseGameMasterBlocks() {
        return refs.canUseGameMasterBlocks();
    }
}
