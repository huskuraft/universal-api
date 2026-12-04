package dev.huskuraft.universal.api.plugin.ftbchunks;

import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.platform.Plugin;

public interface FtbChunksPlugin extends Plugin {

    FtbChunkClaimsManager getClaimManager();

    // the decision FTB Chunks makes when the player edits the block by hand (team, allies, protection settings); server only
    boolean isBlockProtected(Player player, BlockPosition blockPosition);

}
