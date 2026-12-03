package dev.huskuraft.universal.vanilla.plugin.openpac;

import javax.annotation.Nonnull;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.platform.Server;
import dev.huskuraft.universal.api.plugin.openpac.OpenPacChunkClaimsManager;
import dev.huskuraft.universal.api.plugin.openpac.OpenPacPlugin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import xaero.pac.OpenPartiesAndClaims;
import xaero.pac.common.server.api.OpenPACServerAPI;

@AutoService(OpenPacPlugin.class)
public class OpenPacPluginImpl implements OpenPacPlugin {

    /**
     * Open PAC's protection API, which its early releases (0.8.1 and before, on 1.18.2 to 1.19.2)
     * lack. {@link ChunkProtection} is only loaded when it is there; checkPluginApis knows this
     * through plugin_guards in gradle.properties.
     */
    private static final boolean CHUNK_PROTECTION = exists("xaero.pac.common.server.claims.protection.api.IChunkProtectionAPI");

    @Override
    public String getId() {
        return OpenPartiesAndClaims.MOD_ID;
    }

    @Override
    public void init() {
    }

    @Override
    public OpenPacChunkClaimsManager getServerClaimManager(@Nonnull Server server) {
        return OpenPacChunkClaimsManagerImpl.ofNullable(OpenPACServerAPI.get(server.reference()).getServerClaimsManager());
    }

    @Override
    public boolean isBlockProtected(@Nonnull Server server, @Nonnull Player player, @Nonnull World world, @Nonnull BlockPosition blockPosition) {
        if (CHUNK_PROTECTION) {
            return ChunkProtection.isBlockProtected(server, player, world, blockPosition);
        }
        // Without the protection API, Open PAC can only say who owns a claim.
        var claims = getServerClaimManager(server);
        var claim = claims == null ? null : claims.get(world.getDimensionId().location(), blockPosition);
        return claim != null && !claim.getPlayerId().equals(player.getId());
    }

    private static boolean exists(String className) {
        try {
            Class.forName(className, false, OpenPacPluginImpl.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    private static final class ChunkProtection {

        private static boolean isBlockProtected(Server server, Player player, World world, BlockPosition blockPosition) {
            var protection = OpenPACServerAPI.get(server.reference()).getChunkProtection();
            // The 8-argument overload, deprecated since, is the one every release with the API has.
            // Breaking is the strictest block check: the claim's block protection without the
            // exceptions that right-click interactions get.
            return protection.onBlockInteraction(player.reference(), null, null, world.reference(),
                    new BlockPos(blockPosition.x(), blockPosition.y(), blockPosition.z()), up(), true, false);
        }

        /**
         * Direction.UP without naming the field: this bridge serves several Minecraft versions and
         * Forge below 1.20.5 runs on SRG field names, while values() and name() are never renamed.
         */
        private static Direction up() {
            for (var direction : Direction.values()) {
                if (direction.name().equals("UP")) {
                    return direction;
                }
            }
            throw new IllegalStateException("No Direction.UP");
        }
    }

}
