package dev.huskuraft.universal.visualtest.scene;

import java.util.List;

import dev.huskuraft.universal.api.core.Items;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.math.Vector3d;
import dev.huskuraft.universal.api.renderer.LightTexture;
import dev.huskuraft.universal.api.renderer.Renderer;

/**
 * The world scenes. The camera looks north from (0.5, 101.62, 0.5); everything sits around
 * z = -6, about six blocks in front of it.
 */
public final class WorldScenes {

    public static final int WHITE = 0xFFFFFFFF;
    public static final int RED = 0xFFEB0000;
    public static final int YELLOW = 0xFFFFFF00;

    private WorldScenes() {
    }

    public static List<WorldScene> all() {
        return List.of(new Blocks(), new Shapes(), new Labels());
    }

    /**
     * Block previews through the tinted layer: opaque, cutout, translucent and biome-tinted
     * models, each in the three colours effortless uses (place, break, interact). The poppy is
     * crossed transparent planes on every version (the torch only until 1.21.2), which only render
     * whole if transparent texels write no depth.
     */
    static final class Blocks implements WorldScene {

        @Override
        public String name() {
            return "world_blocks";
        }

        @Override
        public void render(Renderer renderer, World world) {
            Items[] items = {Items.STONE, Items.GLASS, Items.GRASS_BLOCK, Items.OAK_LEAVES, Items.TORCH, Items.POPPY};
            int[] colors = {WHITE, RED, YELLOW};
            for (var row = 0; row < colors.length; row++) {
                var layer = VisualTestLayers.tinted(colors[row]);
                for (var column = 0; column < items.length; column++) {
                    Draw.block(renderer, world, layer, items[column], column * 2 - 4, 103 - row * 2, -7);
                }
            }
        }
    }

    /** Translucent planes, solid outline edges and textured translucent faces. */
    static final class Shapes implements WorldScene {

        @Override
        public String name() {
            return "world_shapes";
        }

        @Override
        public void render(Renderer renderer, World world) {
            Draw.plane(renderer, VisualTestLayers.PLANES, -5.0, 99.5, -2.5, 102.0, -6.0, 0x8033CC33);
            Draw.plane(renderer, VisualTestLayers.PLANES, -4.0, 100.5, -1.5, 103.0, -5.5, 0x80CC3333);

            Draw.edges(renderer, VisualTestLayers.OUTLINE_SOLID, new Vector3d(-1, 100, -7), new Vector3d(1, 102, -5), 1 / 16.0, LightTexture.FULL_BRIGHT, 0xFFE8E8E8);
            Draw.cuboid(renderer, VisualTestLayers.OUTLINE_SOLID, new Vector3d(-0.25, 100.75, -6.25), new Vector3d(0.25, 101.25, -5.75), LightTexture.FULL_BRIGHT, 0xFF3399FF);

            Draw.cuboid(renderer, VisualTestLayers.OUTLINE_TRANSLUCENT, new Vector3d(2, 100, -7), new Vector3d(4, 102, -5), LightTexture.FULL_BRIGHT, 0x99FFFFFF);
        }
    }

    /** Camera-facing labels, plain and see-through, in front of and inside a block preview. */
    static final class Labels implements WorldScene {

        @Override
        public String name() {
            return "world_labels";
        }

        @Override
        public void render(Renderer renderer, World world) {
            Draw.block(renderer, world, VisualTestLayers.tinted(WHITE), Items.STONE, 1, 100, -7);
            // Inside the block: only the see-through label may show through its faces.
            Draw.label(renderer, "SEE THROUGH", new Vector3d(1.5, 100.5, -6.5), 0.03f, 0xFFFFFFFF, 0x80000000, true);
            Draw.label(renderer, "HIDDEN", new Vector3d(1.5, 100.2, -6.5), 0.03f, 0xFFFF5555, 0, false);
            Draw.label(renderer, "Plain label 123", new Vector3d(-2.5, 102.5, -6.0), 0.03f, 0xFFFFFFFF, 0, false);
            Draw.label(renderer, "With background", new Vector3d(-2.5, 101.5, -6.0), 0.03f, 0xFFFFFF55, 0x80000000, false);
            Draw.label(renderer, "Big", new Vector3d(-2.5, 100.0, -6.0), 0.08f, 0xFF55FFFF, 0, false);
        }
    }

}
