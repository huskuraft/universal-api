package dev.huskuraft.universal.vanilla.core;

import java.util.Collection;
import java.util.LinkedHashSet;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;

import dev.huskuraft.universal.api.core.BlockInteraction;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.ChunkPosition;
import dev.huskuraft.universal.api.core.Direction;
import dev.huskuraft.universal.api.core.EntityInteraction;
import dev.huskuraft.universal.api.core.Interaction;
import dev.huskuraft.universal.api.core.InteractionHand;
import dev.huskuraft.universal.api.core.InteractionResult;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.math.Matrix3f;
import dev.huskuraft.universal.api.math.Matrix4f;
import dev.huskuraft.universal.api.math.Quaternionf;
import dev.huskuraft.universal.api.math.Vector3d;
import dev.huskuraft.universal.api.math.Vector3i;
import dev.huskuraft.universal.api.renderer.BlendFunction;
import dev.huskuraft.universal.api.renderer.DepthTestFunction;
import dev.huskuraft.universal.api.renderer.LogicOp;
import dev.huskuraft.universal.api.renderer.PolygonMode;
import dev.huskuraft.universal.api.renderer.Shader;
import dev.huskuraft.universal.api.renderer.UniformDescription;
import dev.huskuraft.universal.api.renderer.UniformType;
import dev.huskuraft.universal.api.renderer.VertexFormat;
import dev.huskuraft.universal.api.renderer.programs.CompositeRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class MinecraftConvertor {

    // Sampler names RenderSetup binds a layer's texture, overlay and lightmap under.
    private static final String PRIMARY_SAMPLER = "Sampler0";
    private static final String OVERLAY_SAMPLER = "Sampler1";
    private static final String LIGHTMAP_SAMPLER = "Sampler2";

    public static Quaternionf fromPlatformQuaternion(org.joml.Quaternionf quaternion) {
        return new Quaternionf(quaternion.x(), quaternion.y(), quaternion.z(), quaternion.w());
    }

    public static org.joml.Quaternionf toPlatformQuaternion(Quaternionf quaternion) {
        return new org.joml.Quaternionf(quaternion.x(), quaternion.y(), quaternion.z(), quaternion.w());
    }

    public static Matrix3f fromPlatformMatrix3f(org.joml.Matrix3f matrix) {
        return new Matrix3f(
                matrix.m00(), matrix.m01(), matrix.m02(),
                matrix.m10(), matrix.m11(), matrix.m12(),
                matrix.m20(), matrix.m21(), matrix.m22()
        );
    }

    public static org.joml.Matrix3f toPlatformMatrix3f(Matrix3f matrix) {
        return new org.joml.Matrix3f(
                matrix.m00(), matrix.m01(), matrix.m02(),
                matrix.m10(), matrix.m11(), matrix.m12(),
                matrix.m20(), matrix.m21(), matrix.m22()
        );
    }

    public static Matrix4f fromPlatformMatrix4f(org.joml.Matrix4f matrix) {
        return new Matrix4f(
                matrix.m00(), matrix.m01(), matrix.m02(), matrix.m03(),
                matrix.m10(), matrix.m11(), matrix.m12(), matrix.m13(),
                matrix.m20(), matrix.m21(), matrix.m22(), matrix.m23(),
                matrix.m30(), matrix.m31(), matrix.m32(), matrix.m33()
        );
    }

    public static org.joml.Matrix4f toPlatformMatrix4f(Matrix4f matrix) {
        return new org.joml.Matrix4f(
                matrix.m00(), matrix.m01(), matrix.m02(), matrix.m03(),
                matrix.m10(), matrix.m11(), matrix.m12(), matrix.m13(),
                matrix.m20(), matrix.m21(), matrix.m22(), matrix.m23(),
                matrix.m30(), matrix.m31(), matrix.m32(), matrix.m33()
        );
    }

    public static BlockPos toPlatformBlockPosition(BlockPosition blockPosition) {
        return new BlockPos(blockPosition.x(), blockPosition.y(), blockPosition.z());
    }

    public static ChunkPos toPlatformChunkPosition(ChunkPosition chunkPosition) {
        return new ChunkPos(chunkPosition.x(), chunkPosition.z());
    }

    public static Vec3i toPlatformVector3i(Vector3i vector) {
        return new Vec3i(vector.x(), vector.y(), vector.z());
    }

    public static Vec3 toPlatformVector3d(Vector3d vector) {
        return new Vec3(vector.x(), vector.y(), vector.z());
    }

    public static BlockPosition toPlatformBlockPosition(BlockPos vector) {
        return new BlockPosition(vector.getX(), vector.getY(), vector.getZ());
    }

    public static Vector3d fromPlatformVector3d(Vec3 vector) {
        return new Vector3d(vector.x(), vector.y(), vector.z());
    }

    public static Vector3i fromPlatformVector3i(Vec3i vector) {
        return new Vector3i(vector.getX(), vector.getY(), vector.getZ());
    }

    public static Interaction fromPlatformInteraction(HitResult hitResult) {
        if (hitResult == null) {
            return null;
        }
        if (hitResult instanceof BlockHitResult blockHitResult) {
            return fromPlatformBlockInteraction(blockHitResult);
        }
        if (hitResult instanceof EntityHitResult entityHitResult) {
            return fromPlatformEntityInteraction(entityHitResult);
        }
        throw new IllegalArgumentException("Unknown Interaction: " + hitResult);
    }

    public static EntityInteraction fromPlatformEntityInteraction(EntityHitResult entityHitResult) {
        if (entityHitResult == null) {
            return null;
        }
        return new EntityInteraction(fromPlatformVector3d(entityHitResult.getLocation()), null);
    }

    public static BlockInteraction fromPlatformBlockInteraction(BlockHitResult blockHitResult) {
        if (blockHitResult == null) {
            return null;
        }
        return new BlockInteraction(fromPlatformVector3d(blockHitResult.getLocation()), fromPlatformDirection(blockHitResult.getDirection()), toPlatformBlockPosition(blockHitResult.getBlockPos()), blockHitResult.isInside(), blockHitResult.getType() == BlockHitResult.Type.MISS);
    }

    public static BlockHitResult toPlatformBlockInteraction(BlockInteraction blockInteraction) {
        if (blockInteraction == null) {
            return null;
        }
        return new BlockHitResult(
                toPlatformVector3d(blockInteraction.getPosition()),
                toPlatformDirection(blockInteraction.getDirection()),
                toPlatformBlockPosition(blockInteraction.getBlockPosition()),
                blockInteraction.isInside());
    }

    public static InteractionHand fromPlatformInteractionHand(net.minecraft.world.InteractionHand interactionHand) {
        return switch (interactionHand) {
            case MAIN_HAND -> InteractionHand.MAIN;
            case OFF_HAND -> InteractionHand.OFF;
            // NeoForge lets mods extend enums, and a hand added that way has no API counterpart
            // (effortless #269); callers leave such input to vanilla.
            default -> null;
        };
    }

    public static net.minecraft.world.InteractionHand toPlatformInteractionHand(InteractionHand interactionHand) {
        return switch (interactionHand) {
            case MAIN -> net.minecraft.world.InteractionHand.MAIN_HAND;
            case OFF -> net.minecraft.world.InteractionHand.OFF_HAND;
        };
    }

    public static Direction fromPlatformDirection(net.minecraft.core.Direction direction) {
        return switch (direction) {
            case DOWN -> Direction.DOWN;
            case UP -> Direction.UP;
            case NORTH -> Direction.NORTH;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
            case EAST -> Direction.EAST;
        };
    }

    public static net.minecraft.core.Direction toPlatformDirection(Direction direction) {
        return switch (direction) {
            case DOWN -> net.minecraft.core.Direction.DOWN;
            case UP -> net.minecraft.core.Direction.UP;
            case NORTH -> net.minecraft.core.Direction.NORTH;
            case SOUTH -> net.minecraft.core.Direction.SOUTH;
            case WEST -> net.minecraft.core.Direction.WEST;
            case EAST -> net.minecraft.core.Direction.EAST;
        };
    }


    public static InteractionResult fromPlatformInteractionResult(net.minecraft.world.InteractionResult interactionResult) {
        if (interactionResult instanceof net.minecraft.world.InteractionResult.Success) return InteractionResult.SUCCESS;
        if (interactionResult.consumesAction()) return InteractionResult.CONSUME;
        if (interactionResult instanceof net.minecraft.world.InteractionResult.Pass) return InteractionResult.PASS;
        if (interactionResult instanceof net.minecraft.world.InteractionResult.Fail) return InteractionResult.FAIL;
        if (interactionResult instanceof net.minecraft.world.InteractionResult.TryEmptyHandInteraction) return InteractionResult.PASS;
        return InteractionResult.PASS;
        ////
        ////
    }

    public static BlockPlaceContext toPlatformBlockPlaceContext(Player player, BlockInteraction blockInteraction) {
        return new BlockPlaceContext(
                player.reference(),
                toPlatformInteractionHand(blockInteraction.getHand()),
                player.getItemStack(blockInteraction.getHand()).reference(),
                toPlatformBlockInteraction(blockInteraction)
        );
    }

    public static com.mojang.renderpearl.api.vertex.VertexFormat toPlatformVertexFormat(VertexFormat format) {
        return switch (format) {
            case BLIT_SCREEN -> null;
            case BLOCK -> com.mojang.blaze3d.vertex.DefaultVertexFormat.BLOCK;
            case NEW_ENTITY -> com.mojang.blaze3d.vertex.DefaultVertexFormat.ENTITY;
            case PARTICLE -> com.mojang.blaze3d.vertex.DefaultVertexFormat.PARTICLE;
            case POSITION -> com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION;
            case POSITION_COLOR -> com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR;
            case POSITION_COLOR_NORMAL -> com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_NORMAL;
            case POSITION_COLOR_LIGHTMAP -> com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_LIGHTMAP;
            case POSITION_TEX -> com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX;
            case POSITION_TEX_COLOR -> com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR;
            case POSITION_COLOR_TEX_LIGHTMAP -> com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP;
            case POSITION_TEX_LIGHTMAP_COLOR -> com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR;
            case POSITION_TEX_COLOR_NORMAL -> com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL;
        };
    }

    public static com.mojang.renderpearl.api.pipeline.PrimitiveTopology toPlatformVertexFormatMode(VertexFormat.Mode mode) {
        return switch (mode) {
            case LINES -> com.mojang.renderpearl.api.pipeline.PrimitiveTopology.LINES;
            // Minecraft 26.1 dropped the LINE_STRIP topology; there is no faithful equivalent.
            case LINE_STRIP -> throw new UnsupportedOperationException("LINE_STRIP is not supported since Minecraft 26.1");
            case DEBUG_LINES -> com.mojang.renderpearl.api.pipeline.PrimitiveTopology.DEBUG_LINES;
            case DEBUG_LINE_STRIP -> com.mojang.renderpearl.api.pipeline.PrimitiveTopology.DEBUG_LINE_STRIP;
            case TRIANGLES -> com.mojang.renderpearl.api.pipeline.PrimitiveTopology.TRIANGLES;
            case TRIANGLE_STRIP -> com.mojang.renderpearl.api.pipeline.PrimitiveTopology.TRIANGLE_STRIP;
            case TRIANGLE_FAN -> com.mojang.renderpearl.api.pipeline.PrimitiveTopology.TRIANGLE_FAN;
            case QUADS -> com.mojang.renderpearl.api.pipeline.PrimitiveTopology.QUADS;
        };
    }

    public static com.mojang.renderpearl.api.pipeline.CompareOp toPlatformDepthTestFunction(DepthTestFunction depthTestFunction) {
        // Minecraft 26.2 uses reverse-Z depth, so ordered comparisons are inverted.
        return switch (depthTestFunction) {
            case GL_NEVER -> com.mojang.renderpearl.api.pipeline.CompareOp.NEVER_PASS;
            case GL_LESS -> com.mojang.renderpearl.api.pipeline.CompareOp.GREATER_THAN;
            case GL_EQUAL -> com.mojang.renderpearl.api.pipeline.CompareOp.EQUAL;
            case GL_LEQUAL -> com.mojang.renderpearl.api.pipeline.CompareOp.GREATER_THAN_OR_EQUAL;
            case GL_GREATER -> com.mojang.renderpearl.api.pipeline.CompareOp.LESS_THAN;
            case GL_NOTEQUAL -> com.mojang.renderpearl.api.pipeline.CompareOp.NOT_EQUAL;
            case GL_GEQUAL -> com.mojang.renderpearl.api.pipeline.CompareOp.LESS_THAN_OR_EQUAL;
            case GL_ALWAYS -> com.mojang.renderpearl.api.pipeline.CompareOp.ALWAYS_PASS;
        };
    }

    public static com.mojang.renderpearl.api.pipeline.PolygonMode toPlatformPolygonMode(PolygonMode polygonMode) {
        return switch (polygonMode) {
            case FILL -> com.mojang.renderpearl.api.pipeline.PolygonMode.FILL;
            case WIREFRAME -> com.mojang.renderpearl.api.pipeline.PolygonMode.WIREFRAME;
        };
    }

    public static com.mojang.renderpearl.api.pipeline.BlendFunction toPlatformBlendFunction(BlendFunction blendFunction) {
        return switch (blendFunction) {
            case NO -> null;
            case ADDITIVE -> com.mojang.renderpearl.api.pipeline.BlendFunction.ADDITIVE;
            case LIGHTNING -> com.mojang.renderpearl.api.pipeline.BlendFunction.LIGHTNING;
            case GLINT -> com.mojang.renderpearl.api.pipeline.BlendFunction.GLINT;
            case OVERLAY -> com.mojang.renderpearl.api.pipeline.BlendFunction.OVERLAY;
            case TRANSLUCENT -> com.mojang.renderpearl.api.pipeline.BlendFunction.TRANSLUCENT;
        };
    }


    public static net.minecraft.client.renderer.UniformValue.Type toPlatformUniformType(UniformType uniformType) {
        return switch (uniformType) {
            case INT -> net.minecraft.client.renderer.UniformValue.Type.INT;
            case IVEC3 -> net.minecraft.client.renderer.UniformValue.Type.IVEC3;
            case FLOAT -> net.minecraft.client.renderer.UniformValue.Type.FLOAT;
            case VEC2 -> net.minecraft.client.renderer.UniformValue.Type.VEC2;
            case VEC3 -> net.minecraft.client.renderer.UniformValue.Type.VEC3;
            case VEC4 -> net.minecraft.client.renderer.UniformValue.Type.VEC4;
            case MATRIX4X4 -> net.minecraft.client.renderer.UniformValue.Type.MATRIX4X4;
        };
    }

    public static RenderPipeline toPlatformRenderPipeline(Shader shader) {
        var builder = createPlatformRenderPipelineBuilder(shader, shader.getId().reference(), shader.getSamplers());
        builder.withColorTargetState(toPlatformColorTargetState(shader.getBlendFunction(), shader.getWriteColor(), shader.getWriteAlpha()));
        builder.withDepthStencilState(new com.mojang.renderpearl.api.pipeline.DepthStencilState(
                toPlatformDepthTestFunction(shader.getDepthTestFunction()),
                !Boolean.FALSE.equals(shader.getWriteDepth()),
                shader.getDepthBiasScaleFactor(),
                shader.getDepthBiasConstant()));
        builder.withPolygonMode(toPlatformPolygonMode(shader.getPolygonMode()));
        builder.withCull(shader.getCull());
        // Minecraft 26.1 removed colour logic ops from the render pipeline, so
        // Shader#getColorLogic() has no equivalent here and is intentionally ignored.
        builder.withVertexBinding(0, toPlatformVertexFormat(shader.getVertexFormat()));
        builder.withPrimitiveTopology(toPlatformVertexFormatMode(shader.getVertexFormatMode()));
        return builder.build();
    }

    public static RenderPipeline toPlatformRenderPipeline(String name, Shader shader, VertexFormat vertexFormat, VertexFormat.Mode vertexFormatMode, CompositeRenderState state) {
        var location = Identifier.fromNamespaceAndPath("universal", "render_layer/" + name);
        // Since 26.3 compiling fails when the shader samples anything the layouts leave out, and
        // the API's sampler lists are not complete (entity_translucent samples the lightmap without
        // listing Sampler2). Also declare whatever this layer's RenderSetup binds, using its names.
        var samplers = new LinkedHashSet<>(shader.getSamplers());
        if (state.textureState().location() != null) {
            samplers.add(PRIMARY_SAMPLER);
        }
        if (state.overlayState().overlay()) {
            samplers.add(OVERLAY_SAMPLER);
        }
        if (state.lightmapState().lightmap()) {
            samplers.add(LIGHTMAP_SAMPLER);
        }
        var builder = createPlatformRenderPipelineBuilder(shader, location, samplers);
        var writeColor = state.writeMaskState().writeColor();
        builder.withColorTargetState(toPlatformColorTargetState(state.transparencyState().type(), writeColor, writeColor));
        builder.withDepthStencilState(new com.mojang.renderpearl.api.pipeline.DepthStencilState(
                toPlatformDepthTestFunction(state.depthTestState().function()),
                state.writeMaskState().writeDepth(),
                shader.getDepthBiasScaleFactor(),
                shader.getDepthBiasConstant()));
        builder.withPolygonMode(toPlatformPolygonMode(shader.getPolygonMode()));
        builder.withCull(state.cullState().cull());
        // See above: state.colorLogicState() has no 26.1+ equivalent.
        builder.withVertexBinding(0, toPlatformVertexFormat(vertexFormat));
        builder.withPrimitiveTopology(toPlatformVertexFormatMode(vertexFormatMode));
        return builder.build();
    }

    private static RenderPipeline.Builder createPlatformRenderPipelineBuilder(Shader shader, Identifier location, Collection<String> samplers) {
        var builder = RenderPipeline.builder();
        builder.withLocation(location);
        builder.withVertexShader(shader.getShader().<Identifier>reference());
        builder.withFragmentShader(shader.getShader().<Identifier>reference());

        for (var entry : shader.getShaderDefines().values().entrySet()) {
            builder.withShaderDefine(entry.getKey(), Float.parseFloat(entry.getValue()));
        }
        for (String flag : shader.getShaderDefines().flags()) {
            builder.withShaderDefine(flag);
        }

        // Minecraft 26.1 replaced the flat sampler/uniform lists with Vulkan-style bind
        // group layouts. Custom samplers get their own layout; the standard uniform
        // blocks map onto the layouts vanilla already declares in BindGroupLayouts.
        // Since 26.3 samplers are plain bind group entries of type COMBINED_IMAGE_SAMPLER.
        if (!samplers.isEmpty()) {
            var samplerLayout = com.mojang.renderpearl.api.pipeline.BindGroupLayout.builder();
            for (String sampler : samplers) {
                samplerLayout.withUniform(sampler, com.mojang.renderpearl.api.pipeline.UniformType.COMBINED_IMAGE_SAMPLER);
            }
            builder.withBindGroupLayout(samplerLayout.build());
        }

        var uniformNames = shader.getUniforms().stream().map(UniformDescription::name).toList();
        if (uniformNames.stream().anyMatch(name -> name.equals("ModelViewMat") || name.equals("ColorModulator") || name.equals("ModelOffset") || name.equals("TextureMat") || name.equals("LineWidth"))) {
            builder.withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.DYNAMIC_TRANSFORMS);
        }
        if (uniformNames.contains("ProjMat")) {
            builder.withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.PROJECTION);
        }
        if (uniformNames.stream().anyMatch(name -> name.startsWith("Fog"))) {
            builder.withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.FOG);
        }
        if (uniformNames.stream().anyMatch(name -> name.equals("GameTime") || name.equals("ScreenSize"))) {
            builder.withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.GLOBALS);
        }
        return builder;
    }

    private static com.mojang.renderpearl.api.pipeline.ColorTargetState toPlatformColorTargetState(BlendFunction blendFunction, Boolean writeColor, Boolean writeAlpha) {
        var writeMask = 0;
        if (!Boolean.FALSE.equals(writeColor)) {
            writeMask |= com.mojang.renderpearl.api.pipeline.ColorTargetState.WRITE_COLOR;
        }
        if (!Boolean.FALSE.equals(writeAlpha)) {
            writeMask |= com.mojang.renderpearl.api.pipeline.ColorTargetState.WRITE_ALPHA;
        }
        return new com.mojang.renderpearl.api.pipeline.ColorTargetState(
                java.util.Optional.ofNullable(toPlatformBlendFunction(blendFunction)),
                com.mojang.renderpearl.api.pipeline.ColorTargetState.DEFAULT.format(),
                writeMask);
    }

}
