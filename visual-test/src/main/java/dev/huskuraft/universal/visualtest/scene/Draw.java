package dev.huskuraft.universal.visualtest.scene;

import dev.huskuraft.universal.api.core.BlockItem;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Direction;
import dev.huskuraft.universal.api.core.Items;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.math.Vector3d;
import dev.huskuraft.universal.api.platform.ClientEntrance;
import dev.huskuraft.universal.api.renderer.LightTexture;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.universal.api.text.Text;

// positions are absolute and made camera-relative here, as effortless's renderers do
public final class Draw {

    public static final int BACKDROP_COLOR = 0xFF404850;

    private Draw() {
    }

    private static Vector3d camera(Renderer renderer) {
        return renderer.getCamera().position();
    }

    // fills the whole view behind every scene
    public static void backdrop(Renderer renderer) {
        var z = -20.0;
        box(renderer, VisualTestLayers.BACKDROP, new Vector3d(-60, 40, z), new Vector3d(60, 160, z), LightTexture.FULL_BRIGHT, BACKDROP_COLOR, Direction.UP);
    }

    // min and max must share the face's axis coordinate
    private static void box(Renderer renderer, RenderLayer layer, Vector3d min, Vector3d max, int light, int color, Direction face) {
        var c = camera(renderer);
        var a = min.sub(c);
        var b = max.sub(c);
        renderer.renderQuad(layer,
                new Vector3d(a.x(), a.y(), a.z()),
                new Vector3d(b.x(), a.y(), a.z()),
                new Vector3d(b.x(), b.y(), a.z()),
                new Vector3d(a.x(), b.y(), a.z()),
                light, color, face);
    }

    // every face wound counter-clockwise seen from outside, so culling layers keep the faces
    public static void cuboid(Renderer renderer, RenderLayer layer, Vector3d min, Vector3d max, int light, int color) {
        cuboid(renderer, layer, min, max, light, color, null);
    }

    // a null normal gives each face its own; effortless's outlines use up for every face (disableNormals)
    public static void cuboid(Renderer renderer, RenderLayer layer, Vector3d min, Vector3d max, int light, int color, Direction normal) {
        var c = camera(renderer);
        var x0 = min.x() - c.x();
        var y0 = min.y() - c.y();
        var z0 = min.z() - c.z();
        var x1 = max.x() - c.x();
        var y1 = max.y() - c.y();
        var z1 = max.z() - c.z();
        renderer.renderQuad(layer, new Vector3d(x0, y1, z0), new Vector3d(x0, y1, z1), new Vector3d(x1, y1, z1), new Vector3d(x1, y1, z0), light, color, normal != null ? normal : Direction.UP);
        renderer.renderQuad(layer, new Vector3d(x0, y0, z0), new Vector3d(x1, y0, z0), new Vector3d(x1, y0, z1), new Vector3d(x0, y0, z1), light, color, normal != null ? normal : Direction.DOWN);
        renderer.renderQuad(layer, new Vector3d(x0, y0, z0), new Vector3d(x0, y1, z0), new Vector3d(x1, y1, z0), new Vector3d(x1, y0, z0), light, color, normal != null ? normal : Direction.NORTH);
        renderer.renderQuad(layer, new Vector3d(x0, y0, z1), new Vector3d(x1, y0, z1), new Vector3d(x1, y1, z1), new Vector3d(x0, y1, z1), light, color, normal != null ? normal : Direction.SOUTH);
        renderer.renderQuad(layer, new Vector3d(x0, y0, z0), new Vector3d(x0, y0, z1), new Vector3d(x0, y1, z1), new Vector3d(x0, y1, z0), light, color, normal != null ? normal : Direction.WEST);
        renderer.renderQuad(layer, new Vector3d(x1, y0, z0), new Vector3d(x1, y1, z0), new Vector3d(x1, y1, z1), new Vector3d(x1, y0, z1), light, color, normal != null ? normal : Direction.EAST);
    }

    public static void edges(Renderer renderer, RenderLayer layer, Vector3d min, Vector3d max, double width, int light, int color) {
        edges(renderer, layer, min, max, width, light, color, null);
    }

    public static void edges(Renderer renderer, RenderLayer layer, Vector3d min, Vector3d max, double width, int light, int color, Direction normal) {
        var h = width / 2;
        double[] xs = {min.x(), max.x()};
        double[] ys = {min.y(), max.y()};
        double[] zs = {min.z(), max.z()};
        for (var y : ys) {
            for (var z : zs) {
                cuboid(renderer, layer, new Vector3d(min.x() - h, y - h, z - h), new Vector3d(max.x() + h, y + h, z + h), light, color, normal);
            }
        }
        for (var x : xs) {
            for (var z : zs) {
                cuboid(renderer, layer, new Vector3d(x - h, min.y() + h, z - h), new Vector3d(x + h, max.y() - h, z + h), light, color, normal);
            }
        }
        for (var x : xs) {
            for (var y : ys) {
                cuboid(renderer, layer, new Vector3d(x - h, y - h, min.z() + h), new Vector3d(x + h, y + h, max.z() - h), light, color, normal);
            }
        }
    }

    // effortless draws its planes with an up normal, so they are lit evenly
    public static void plane(Renderer renderer, RenderLayer layer, double x0, double y0, double x1, double y1, double z, int color) {
        box(renderer, layer, new Vector3d(x0, y0, z), new Vector3d(x1, y1, z), LightTexture.FULL_BRIGHT, color, Direction.UP);
    }

    public static void block(Renderer renderer, World world, RenderLayer layer, Items item, int x, int y, int z) {
        var blockItem = (BlockItem) item.item();
        var position = BlockPosition.at(x, y, z);
        renderer.pushPose();
        renderer.translate(position.toVector3d().sub(camera(renderer)));
        renderer.renderBlockState(layer, world, position, blockItem.getBlock().getDefaultBlockState());
        renderer.popPose();
    }

    // effortless's BatchOperationRenderer scales its previews by 129/128 around their centre
    public static void previewBlock(Renderer renderer, World world, RenderLayer layer, Items item, int x, int y, int z) {
        var blockItem = (BlockItem) item.item();
        var position = BlockPosition.at(x, y, z);
        var scale = 129f / 128f;
        renderer.pushPose();
        renderer.translate(position.toVector3d().sub(camera(renderer)));
        renderer.translate((scale - 1) / -2f, (scale - 1) / -2f, (scale - 1) / -2f);
        renderer.scale(scale, scale, scale);
        renderer.renderBlockState(layer, world, position, blockItem.getBlock().getDefaultBlockState());
        renderer.popPose();
    }

    public static void label(Renderer renderer, String string, Vector3d position, float scale, int color, int background, boolean seeThrough) {
        var typeface = ClientEntrance.getInstance().getClient().getTypeface();
        var text = Text.text(string);
        renderer.pushPose();
        renderer.translate(position.sub(camera(renderer)));
        renderer.rotate(renderer.getCamera().rotation());
        renderer.scale(-scale, -scale, scale);
        var x = -typeface.measureWidth(text) / 2;
        var y = -typeface.getLineHeight() / 2;
        if (background != 0) {
            renderer.renderText(typeface, text, x, y, color, background, false, seeThrough, LightTexture.FULL_BRIGHT);
        }
        renderer.renderText(typeface, text, x, y, color, 0, false, seeThrough, LightTexture.FULL_BRIGHT);
        renderer.popPose();
    }

}
