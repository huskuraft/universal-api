package dev.huskuraft.universal.vanilla.plugin.ftbchunks;

import com.google.auto.service.AutoService;

import dev.ftb.mods.ftbchunks.FTBChunks;
import dev.ftb.mods.ftbchunks.data.ClaimedChunk;
import dev.ftb.mods.ftbchunks.data.ClaimedChunkManager;
import dev.ftb.mods.ftbchunks.data.FTBChunksAPI;
import dev.ftb.mods.ftbchunks.data.Protection;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.plugin.ftbchunks.FtbChunkClaimsManager;
import dev.huskuraft.universal.api.plugin.ftbchunks.FtbChunksPlugin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Objects;

@AutoService(FtbChunksPlugin.class)
public class FtbChunksPluginImpl implements FtbChunksPlugin {

    private static final Method PROTECT = findProtect();

    static  {
        Objects.requireNonNull(FTBChunksAPI.class);
        Objects.requireNonNull(ClaimedChunkManager.class);
        Objects.requireNonNull(ClaimedChunk.class);
    }

    @Override
    public String getId() {
        return FTBChunks.MOD_ID;
    }

    @Override
    public void init() {
    }

    @Override
    public FtbChunkClaimsManager getClaimManager() {
        // FTB Chunks only has a claim manager on the server; getManager() throws on a client
        return FTBChunksAPI.isManagerLoaded() ? FtbChunkClaimsManagerImpl.ofNullable(FTBChunksAPI.getManager()) : null;
    }

    @Override
    public boolean isBlockProtected(Player player, BlockPosition blockPosition) {
        var arguments = new Object[]{player.reference(), mainHand(), toBlockPos(blockPosition), Protection.EDIT_BLOCK, null};
        try {
            return (boolean) PROTECT.invoke(FTBChunksAPI.getManager(), Arrays.copyOf(arguments, PROTECT.getParameterCount()));
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    // protect(entity, hand, pos, protection) up to 1802.3.5 and 1902.3.9, with a target entity after; no release has both
    private static Method findProtect() {
        for (var method : ClaimedChunkManager.class.getMethods()) {
            if (method.getName().equals("protect") && (method.getParameterCount() == 4 || method.getParameterCount() == 5)) {
                return method;
            }
        }
        throw new IllegalStateException("No ClaimedChunkManager.protect");
    }

    private static BlockPos toBlockPos(BlockPosition blockPosition) {
        return new BlockPos(blockPosition.x(), blockPosition.y(), blockPosition.z());
    }

    // InteractionHand.MAIN_HAND without naming the field: Forge below 1.20.5 runs on SRG field names
    private static InteractionHand mainHand() {
        for (var hand : InteractionHand.values()) {
            if (hand.name().equals("MAIN_HAND")) {
                return hand;
            }
        }
        throw new IllegalStateException("No InteractionHand.MAIN_HAND");
    }

}
