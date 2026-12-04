package dev.huskuraft.universal.api.plugin.openpac;

import javax.annotation.Nonnull;

import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.platform.Plugin;
import dev.huskuraft.universal.api.platform.Server;

public interface OpenPacPlugin extends Plugin {

    OpenPacChunkClaimsManager getServerClaimManager(@Nonnull Server server);

    // the decision Open PAC makes when the player breaks the block by hand; server only
    boolean isBlockProtected(@Nonnull Server server, @Nonnull Player player, @Nonnull World world, @Nonnull BlockPosition blockPosition);

}
