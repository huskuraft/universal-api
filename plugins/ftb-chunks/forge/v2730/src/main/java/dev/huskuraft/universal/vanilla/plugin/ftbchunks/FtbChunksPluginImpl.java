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

import java.util.Objects;

@AutoService(FtbChunksPlugin.class)
public class FtbChunksPluginImpl implements FtbChunksPlugin {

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
        return FTBChunksAPI.getManager().protect(player.reference(), mainHand(), toBlockPos(blockPosition), Protection.EDIT_BLOCK);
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
