package dev.huskuraft.universal.api.plugin.openpac;

import javax.annotation.Nonnull;

import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.platform.Plugin;
import dev.huskuraft.universal.api.platform.Server;

public interface OpenPacPlugin extends Plugin {

    OpenPacChunkClaimsManager getServerClaimManager(@Nonnull Server server);

    /**
     * Whether Open PAC protects the block from the player changing it: the same decision it makes
     * when the player breaks that block by hand, so it covers the claim's owner, party and allies,
     * server claims, and each claim's protection options. A claim's owner alone does not decide
     * it; server claims with protection turned off, for one, allow everyone. Server only, and
     * sends the player no message.
     */
    boolean isBlockProtected(@Nonnull Server server, @Nonnull Player player, @Nonnull World world, @Nonnull BlockPosition blockPosition);

}
