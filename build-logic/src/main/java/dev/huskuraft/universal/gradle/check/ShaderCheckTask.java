package dev.huskuraft.universal.gradle.check;

import java.io.File;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Every uniform and sampler a shader's GLSL actually uses must be declared to Minecraft, or it is
 * never bound: the GLSL reads texture unit 0 or a zero uniform and draws wrong without an error.
 *
 * <p>Up to 1.21.4 a shader is declared by its {@code shaders/core/*.json}; from 1.21.5 by the
 * {@code Shader} definitions in common's {@code Shaders.java}, which every pipeline module turns
 * into a render pipeline. Those definitions are checked against each pipeline module's GLSL, for
 * samplers and for the vertex inputs their vertex format provides.
 */
public abstract class ShaderCheckTask extends StaticCheckTask {

    /** 1.21.5: shaders are built into render pipelines from Shaders.java; JSON programs before. */
    private static final int PIPELINE_DATA_VERSION = 4325;

    private static final Pattern UNIFORM = Pattern.compile("^\\s*(?:layout\\s*\\([^)]*\\)\\s*)?uniform\\s+(\\w+)\\s+(\\w+)", Pattern.MULTILINE);
    private static final Pattern INCLUDE = Pattern.compile("#(?:moj_import|include)\\s*[<\"]([^>\"]+)[>\"]");
    private static final Pattern INPUT = Pattern.compile("^\\s*(?:layout\\s*\\([^)]*\\)\\s*)?in\\s+\\w+\\s+(\\w+)\\s*;", Pattern.MULTILINE);
    private static final Pattern SHADER = Pattern.compile("public\\s+static\\s+(?:final\\s+)?Shader\\s+(\\w+)\\s*=\\s*Shader\\.builder\\(\\)(.*?)\\.build\\(\\);", Pattern.DOTALL);

    /** Minecraft's DefaultVertexFormat element names, which are the vertex shader input names. */
    private static final Map<String, List<String>> VERTEX_FORMATS = Map.ofEntries(
            Map.entry("BLOCK", List.of("Position", "Color", "UV0", "UV2", "Normal")),
            Map.entry("NEW_ENTITY", List.of("Position", "Color", "UV0", "UV1", "UV2", "Normal")),
            Map.entry("POSITION_COLOR", List.of("Position", "Color")),
            Map.entry("POSITION_COLOR_NORMAL", List.of("Position", "Color", "Normal")),
            Map.entry("POSITION_COLOR_LIGHTMAP", List.of("Position", "Color", "UV2")),
            Map.entry("POSITION_TEX", List.of("Position", "UV0")),
            Map.entry("POSITION_TEX_COLOR", List.of("Position", "UV0", "Color")),
            Map.entry("POSITION_COLOR_TEX_LIGHTMAP", List.of("Position", "Color", "UV0", "UV2")),
            Map.entry("POSITION_TEX_LIGHTMAP_COLOR", List.of("Position", "UV0", "UV2", "Color")),
            Map.entry("POSITION_TEX_COLOR_NORMAL", List.of("Position", "UV0", "Color", "Normal")));

    record Glsl(Set<String> uniforms, Set<String> samplers, Set<String> inputs) {
    }

    record Definition(String name, String shader, Set<String> samplers, String vertexFormat) {
    }

    @Override
    protected void check() {
        var definitions = definitions();
        for (var module : modules("fabric", "forge", "neoforge")) {
            var core = new File(module, "src/main/resources/assets/universal/shaders/core");
            if (!core.isDirectory()) {
                continue;
            }
            var jsons = core.listFiles(file -> file.getName().endsWith(".json"));
            if (dataVersion(module) < PIPELINE_DATA_VERSION) {
                for (var json : jsons == null ? new File[0] : jsons) {
                    checkJson(module, json);
                }
            } else {
                // Decided by version, not by what files exist: pipeline modules may still carry
                // the JSON programs of the module they were copied from, which nothing reads.
                if (jsons != null && jsons.length > 0) {
                    note(relative(core) + ": " + jsons.length + " JSON shader program(s) unused since 1.21.5");
                }
                for (var definition : definitions) {
                    checkDefinition(module, core, definition);
                }
            }
        }
    }

    private List<Definition> definitions() {
        var file = new File(root(), "common/src/main/java/dev/huskuraft/universal/api/renderer/Shaders.java");
        var result = new java.util.ArrayList<Definition>();
        Matcher matcher = SHADER.matcher(read(file));
        while (matcher.find()) {
            var body = matcher.group(2);
            var samplers = new LinkedHashSet<String>();
            var sampler = Pattern.compile("withSampler\\(\"(\\w+)\"\\)").matcher(body);
            while (sampler.find()) {
                samplers.add(sampler.group(1));
            }
            var shader = Pattern.compile("withShader\\(ResourceLocation\\.universal\\(\"([^\"]+)\"\\)\\)").matcher(body);
            var format = Pattern.compile("withVertexFormat\\(VertexFormat\\.(\\w+)").matcher(body);
            if (shader.find()) {
                result.add(new Definition(matcher.group(1), shader.group(1), samplers, format.find() ? format.group(1) : null));
            }
        }
        if (result.isEmpty()) {
            problem("no Shader definitions found in " + relative(file));
        }
        return result;
    }

    private void checkDefinition(File module, File core, Definition definition) {
        var name = definition.shader().substring(definition.shader().lastIndexOf('/') + 1);
        var vertex = new File(core, name + ".vsh");
        var fragment = new File(core, name + ".fsh");
        var label = relative(module) + " Shaders." + definition.name();
        if (!vertex.isFile() || !fragment.isFile()) {
            problem(label + ": " + definition.shader() + " has no .vsh/.fsh in " + relative(core));
            return;
        }
        var vsh = parse(vertex, new HashSet<>());
        var fsh = parse(fragment, new HashSet<>());
        var used = new TreeSet<String>();
        used.addAll(used(vertex, vsh.samplers()));
        used.addAll(used(fragment, fsh.samplers()));
        used.removeAll(definition.samplers());
        if (!used.isEmpty()) {
            problem(label + ": GLSL samples " + used + " that the definition does not declare (withSampler)");
        }
        var elements = VERTEX_FORMATS.get(definition.vertexFormat());
        if (elements != null) {
            var inputs = new TreeSet<>(vsh.inputs());
            inputs.removeAll(elements);
            if (!inputs.isEmpty()) {
                problem(label + ": vertex shader reads " + inputs + " that " + definition.vertexFormat() + " does not provide " + elements);
            }
        }
    }

    private void checkJson(File module, File json) {
        var label = relative(module) + " " + json.getName();
        JsonObject data;
        try {
            data = JsonParser.parseString(read(json)).getAsJsonObject();
        } catch (RuntimeException e) {
            problem(label + ": invalid JSON (" + e.getMessage() + ")");
            return;
        }
        var shaders = json.getParentFile().getParentFile();
        var vertex = locate(shaders, data.has("vertex") ? data.get("vertex").getAsString() : "", ".vsh");
        var fragment = locate(shaders, data.has("fragment") ? data.get("fragment").getAsString() : "", ".fsh");
        for (var file : new File[]{vertex, fragment}) {
            if (!file.isFile()) {
                problem(label + ": missing " + relative(file));
                return;
            }
        }
        var vsh = parse(vertex, new HashSet<>());
        var fsh = parse(fragment, new HashSet<>());
        var declaredSamplers = names(data, "samplers");
        var declaredUniforms = names(data, "uniforms");
        var samplers = new TreeSet<String>();
        samplers.addAll(used(vertex, vsh.samplers()));
        samplers.addAll(used(fragment, fsh.samplers()));
        samplers.removeAll(declaredSamplers);
        if (!samplers.isEmpty()) {
            problem(label + ": GLSL samples " + samplers + " not declared in the JSON");
        }
        var uniforms = new TreeSet<String>();
        uniforms.addAll(used(vertex, vsh.uniforms()));
        uniforms.addAll(used(fragment, fsh.uniforms()));
        uniforms.removeAll(declaredUniforms);
        if (!uniforms.isEmpty()) {
            problem(label + ": GLSL reads uniforms " + uniforms + " not declared in the JSON");
        }
        if (data.has("attributes") && dataVersion(module) < 4082) {
            var attributes = new HashSet<String>();
            data.getAsJsonArray("attributes").forEach(element -> attributes.add(element.getAsString()));
            // Position is implied by every legacy shader program.
            attributes.add("Position");
            var inputs = new TreeSet<>(vsh.inputs());
            inputs.removeAll(attributes);
            if (!inputs.isEmpty()) {
                problem(label + ": vertex inputs " + inputs + " not in the JSON attributes " + attributes);
            }
        }
    }

    /** "universal:core/block" and plain "block" both name a file under shaders/ or shaders/core/. */
    private static File locate(File shaders, String name, String extension) {
        var path = name.contains(":") ? name.substring(name.indexOf(':') + 1) : name;
        var direct = new File(shaders, path + extension);
        return direct.isFile() ? direct : new File(shaders, "core/" + path + extension);
    }

    private static Set<String> names(JsonObject data, String key) {
        var names = new HashSet<String>();
        if (data.has(key)) {
            data.getAsJsonArray(key).forEach(element -> names.add(element.getAsJsonObject().get("name").getAsString()));
        }
        return names;
    }

    private static Glsl parse(File file, Set<File> seen) {
        var uniforms = new LinkedHashSet<String>();
        var samplers = new LinkedHashSet<String>();
        var inputs = new LinkedHashSet<String>();
        if (!file.isFile() || !seen.add(file)) {
            return new Glsl(uniforms, samplers, inputs);
        }
        var text = read(file);
        var uniform = UNIFORM.matcher(text);
        while (uniform.find()) {
            (uniform.group(1).startsWith("sampler") ? samplers : uniforms).add(uniform.group(2));
        }
        var input = INPUT.matcher(text);
        while (input.find()) {
            inputs.add(input.group(1));
        }
        var include = INCLUDE.matcher(text);
        while (include.find()) {
            var target = include.group(1);
            if (!target.contains(":") || target.startsWith("universal:")) {
                var path = target.substring(target.indexOf(':') + 1);
                var included = parse(new File(file.getParentFile().getParentFile(), "include/" + path), seen);
                uniforms.addAll(included.uniforms());
                samplers.addAll(included.samplers());
            }
        }
        return new Glsl(uniforms, samplers, inputs);
    }

    /** The names, among the declared ones, that the file's code (not its declarations) mentions. */
    private static Set<String> used(File file, Set<String> names) {
        var body = read(file).replaceAll("(?m)^\\s*(?:layout\\s*\\([^)]*\\)\\s*)?uniform\\s+.*$", "");
        var used = new LinkedHashMap<String, Boolean>();
        for (var name : names) {
            if (Pattern.compile("\\b" + Pattern.quote(name) + "\\b").matcher(body).find()) {
                used.put(name, true);
            }
        }
        return used.keySet();
    }

}
