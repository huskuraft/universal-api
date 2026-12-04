package dev.huskuraft.universal.vanilla.plugin.ftbchunks;

import com.google.auto.service.AutoService;

import dev.ftb.mods.ftbchunks.api.ClaimedChunk;
import dev.ftb.mods.ftbchunks.api.ClaimedChunkManager;
import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftbchunks.api.Protection;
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
        Objects.requireNonNull(FTBChunksAPI.api());
        Objects.requireNonNull(ClaimedChunkManager.class);
        Objects.requireNonNull(ClaimedChunk.class);
    }

    @Override
    public String getId() {
        return FTBChunksAPI.MOD_ID;
    }

    @Override
    public void init() {
    }

    @Override
    public FtbChunkClaimsManager getClaimManager() {
        // FTB Chunks only has a claim manager on the server; getManager() throws on a client
        var api = FTBChunksAPI.api();
        return api.isManagerLoaded() ? FtbChunkClaimsManagerImpl.ofNullable(api.getManager()) : null;
    }

    @Override
    public boolean isBlockProtected(Player player, BlockPosition blockPosition) {
        return FTBChunksAPI.api().getManager().shouldPreventInteraction(player.reference(), mainHand(), toBlockPos(blockPosition), Protection.EDIT_BLOCK, null);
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
