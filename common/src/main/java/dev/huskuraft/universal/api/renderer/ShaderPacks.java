package dev.huskuraft.universal.api.renderer;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

// Iris (and Oculus, which keeps its API) draws the level into its own targets while a shader pack is in use, and only
// what it draws with the pack's programs reaches the picture: up to 1.21.4 it swaps vanilla's shaders for them, which
// the loader modules fall back to while a pack is in use, and from 1.21.5 it takes any pipeline it is told about
public final class ShaderPacks {

    private static final MethodHandle IS_SHADER_PACK_IN_USE = findIsShaderPackInUse();

    private ShaderPacks() {
    }

    public static boolean isInUse() {
        if (IS_SHADER_PACK_IN_USE == null) {
            return false;
        }
        try {
            return (boolean) IS_SHADER_PACK_IN_USE.invokeExact();
        } catch (Throwable e) {
            return false;
        }
    }

    // the program Iris draws the pipeline with, the one it picks for the shader's vanilla twin
    public static void assignPipeline(Object pipeline, Shader shader) {
        var program = getProgram(shader);
        if (program == null) {
            return;
        }
        try {
            var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            var programs = Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
            var instance = api.getMethod("getInstance").invoke(null);
            for (var method : api.getMethods()) {
                if (!method.getName().equals("assignPipeline") || method.getParameterCount() != 2 || !method.getParameterTypes()[0].isInstance(pipeline)) {
                    continue;
                }
                for (var constant : programs.getEnumConstants()) {
                    if (((Enum<?>) constant).name().equals(program)) {
                        method.invoke(instance, pipeline, constant);
                    }
                }
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            // no Iris, or one without the API: the pipeline draws as it always did
        }
    }

    private static String getProgram(Shader shader) {
        if (shader == Shaders.SOLID || shader == Shaders.ENTITY_SOLID || shader == Shaders.TINTED_OUTLINE) {
            return "BLOCK";
        }
        // an entity program: Iris only takes its terrain translucent program in the translucent terrain pass, and level
        // meshes draw after the solid features
        if (shader == Shaders.ENTITY_TRANSLUCENT) {
            return "ENTITIES_TRANSLUCENT";
        }
        if (shader == Shaders.POSITION_COLOR) {
            return "BASIC";
        }
        return null;
    }

    private static MethodHandle findIsShaderPackInUse() {
        try {
            var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            var lookup = MethodHandles.publicLookup();
            var getInstance = lookup.findStatic(api, "getInstance", MethodType.methodType(api));
            var isShaderPackInUse = lookup.findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class));
            return MethodHandles.filterReturnValue(getInstance, isShaderPackInUse);
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

}
