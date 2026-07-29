package dev.ftb.mods.ftbchunks.api.client.minimap;

import net.minecraft.resources.Identifier;

/**
 * An entry point for developers to create custom minimap info components.
 */
public interface MinimapInfoComponent {
    /**
     * The ID of this component.
     */
    Identifier id();
}
