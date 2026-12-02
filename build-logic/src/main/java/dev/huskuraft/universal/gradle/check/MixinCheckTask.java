package dev.huskuraft.universal.gradle.check;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import com.google.gson.JsonParser;

/**
 * Every Fabric mixin must find what it names in every Minecraft version its module claims
 * ({@code minecraft_version_list}): the target class, the injected method, the call or field an
 * {@code @At} targets inside it, {@code @Shadow} members and {@code @Accessor}/{@code @Invoker}
 * targets. A miss only shows at launch, as a crash, on exactly the version that lacks it.
 *
 * <p>Checked against the named Minecraft jars Loom has cached under
 * {@code .gradle/loom-cache/minecraftMaven}; a claimed version with no cached jar is noted as
 * unchecked (compile the module once with {@code -Pminecraft_version=<version>} to cache it).
 */
public abstract class MixinCheckTask extends StaticCheckTask {

    private static final String INJECTORS = "Inject|Redirect|ModifyArg|ModifyArgs|ModifyVariable|ModifyConstant|WrapOperation|WrapWithCondition|ModifyExpressionValue|ModifyReturnValue";

    record Method(String desc, Set<String> refs) {
    }

    record ClassInfo(String superName, List<String> interfaces, Map<String, List<Method>> methods, Set<String> fields) {
    }

    /** A named Minecraft jar, read class by class on demand. */
    static final class Jar implements AutoCloseable {

        private final ZipFile zip;
        private final Map<String, Optional<ClassInfo>> classes = new HashMap<>();

        Jar(File file) throws IOException {
            this.zip = new ZipFile(file);
        }

        Optional<ClassInfo> get(String className) {
            return classes.computeIfAbsent(className.replace('.', '/'), this::load);
        }

        private Optional<ClassInfo> load(String internalName) {
            var entry = zip.getEntry(internalName + ".class");
            if (entry == null) {
                return Optional.empty();
            }
            try (var input = zip.getInputStream(entry)) {
                var methods = new LinkedHashMap<String, List<Method>>();
                var fields = new HashSet<String>();
                var header = new String[1];
                var interfaces = new ArrayList<String>();
                new ClassReader(input).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public void visit(int version, int access, String name, String signature, String superName, String[] ifaces) {
                        header[0] = superName;
                        if (ifaces != null) {
                            interfaces.addAll(List.of(ifaces));
                        }
                    }

                    @Override
                    public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                        fields.add(name);
                        return null;
                    }

                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                        var refs = new HashSet<String>();
                        methods.computeIfAbsent(name, key -> new ArrayList<>()).add(new Method(descriptor, refs));
                        return new MethodVisitor(Opcodes.ASM9) {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                                refs.add(owner + "." + name + ":" + descriptor);
                            }

                            @Override
                            public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                                refs.add(owner + "." + name + ":" + descriptor);
                            }
                        };
                    }
                }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                return Optional.of(new ClassInfo(header[0], interfaces, methods, fields));
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + internalName, e);
            }
        }

        /** The class and its supertypes inside this jar, nearest first. */
        List<ClassInfo> hierarchy(String className) {
            var result = new ArrayList<ClassInfo>();
            var pending = new ArrayList<String>(List.of(className.replace('.', '/')));
            var seen = new HashSet<String>();
            while (!pending.isEmpty()) {
                var next = pending.remove(0);
                if (!seen.add(next)) {
                    continue;
                }
                get(next).ifPresent(info -> {
                    result.add(info);
                    if (info.superName() != null) {
                        pending.add(info.superName());
                    }
                    pending.addAll(info.interfaces());
                });
            }
            return result;
        }

        @Override
        public void close() throws IOException {
            zip.close();
        }
    }

    record Mixin(String name, String text, List<String> targets) {
    }

    @Override
    protected void check() throws IOException {
        for (var module : modules("fabric")) {
            var mixins = parseMixins(module);
            checkConfig(module, mixins);
            var versions = property(module, "minecraft_version_list");
            if (versions == null) {
                note(relative(module) + ": no minecraft_version_list");
                continue;
            }
            for (var version : versions.split(",")) {
                version = version.trim();
                var jar = cachedJar(version);
                if (jar == null) {
                    note(relative(module) + ": no cached Minecraft " + version + " jar, not checked");
                    continue;
                }
                try (var minecraft = new Jar(jar)) {
                    for (var mixin : mixins.values()) {
                        checkMixin(relative(module) + " @ " + version, minecraft, mixin);
                    }
                }
            }
        }
    }

    /** Loom's named (merged) Minecraft jar for a version, if it is cached. */
    private File cachedJar(String version) {
        var maven = new File(root(), ".gradle/loom-cache/minecraftMaven/net/minecraft");
        var artifacts = maven.listFiles(File::isDirectory);
        if (artifacts == null) {
            return null;
        }
        for (var artifact : artifacts) {
            if (!artifact.getName().startsWith("minecraft-merged")) {
                continue;
            }
            var versions = artifact.listFiles(dir -> dir.isDirectory() && (dir.getName().equals(version) || dir.getName().startsWith(version + "-loom.mappings")));
            if (versions == null) {
                continue;
            }
            for (var dir : versions) {
                var jars = dir.listFiles(file -> file.getName().endsWith(".jar") && !file.getName().endsWith("-sources.jar"));
                if (jars != null && jars.length > 0) {
                    return jars[0];
                }
            }
        }
        return null;
    }

    private Map<String, Mixin> parseMixins(File module) throws IOException {
        var mixins = new LinkedHashMap<String, Mixin>();
        var dir = new File(module, "src/main/java/dev/huskuraft/universal/fabric/mixin");
        if (!dir.isDirectory()) {
            return mixins;
        }
        try (var files = java.nio.file.Files.walk(dir.toPath())) {
            for (var path : files.filter(p -> p.toString().endsWith(".java")).sorted().toList()) {
                var text = read(path.toFile());
                var simple = path.getFileName().toString().replace(".java", "");
                var targets = new ArrayList<String>();
                var mixin = Pattern.compile("@Mixin\\s*\\(").matcher(text);
                if (mixin.find()) {
                    var header = balanced(text, mixin.end() - 1);
                    var imports = imports(text);
                    var classes = Pattern.compile("([\\w.]+)\\.class").matcher(header);
                    while (classes.find()) {
                        targets.add(qualify(imports, classes.group(1)));
                    }
                    var strings = Pattern.compile("targets\\s*=\\s*\\{?\\s*\"([^\"]+)\"").matcher(header);
                    while (strings.find()) {
                        targets.add(strings.group(1).replace('/', '.'));
                    }
                }
                mixins.put(simple, new Mixin(simple, text, targets));
            }
        }
        return mixins;
    }

    private void checkMixin(String where, Jar jar, Mixin mixin) {
        if (mixin.targets().isEmpty()) {
            return;
        }
        var live = new ArrayList<String>();
        for (var target : mixin.targets()) {
            if (jar.get(target).isEmpty()) {
                problem(where + ": " + mixin.name() + " targets " + target + ", which does not exist");
            } else {
                live.add(target);
            }
        }
        if (live.isEmpty()) {
            return;
        }
        var text = mixin.text();
        var injector = Pattern.compile("@(" + INJECTORS + ")\\s*\\(").matcher(text);
        while (injector.find()) {
            var body = balanced(text, injector.end() - 1);
            var method = Pattern.compile("method\\s*=\\s*(\\{[^}]*}|\"[^\"]*\")").matcher(body);
            if (!method.find()) {
                continue;
            }
            for (var spec : strings(method.group(1))) {
                if (spec.matches("(method_\\d+|lambda\\$).*")) {
                    continue; // intermediary and synthetic names have no Mojang name to look up
                }
                var hits = new ArrayList<Method>();
                for (var target : live) {
                    hits.addAll(methods(jar, target, spec));
                }
                if (hits.isEmpty()) {
                    problem(where + ": " + mixin.name() + " @" + injector.group(1) + " method \"" + spec + "\" not found in " + String.join(", ", simpleNames(live)));
                    continue;
                }
                var at = Pattern.compile("@At\\s*\\(").matcher(body);
                while (at.find()) {
                    checkAt(where, mixin, spec, hits, balanced(body, at.end() - 1));
                }
            }
        }
        var shadow = Pattern.compile("@Shadow[^;{]*?\\s([\\w$]+)\\s*(\\(|;|=)").matcher(text);
        while (shadow.find()) {
            var name = shadow.group(1);
            var isMethod = shadow.group(2).equals("(");
            if (!hasMember(jar, live, name, isMethod)) {
                problem(where + ": " + mixin.name() + " @Shadow " + name + " not found in " + String.join(", ", simpleNames(live)));
            }
        }
        var accessor = Pattern.compile("@(Accessor|Invoker)\\s*(\\(\\s*(?:value\\s*=\\s*)?\"([^\"]+)\"[^)]*\\))?\\s*(?:public\\s+|static\\s+|abstract\\s+)*[\\w<>\\[\\],. ?]+\\s+(\\w+)\\s*\\(").matcher(text);
        while (accessor.find()) {
            var kind = accessor.group(1);
            var name = accessor.group(3);
            if (name == null) {
                name = accessor.group(4).replaceFirst("^(get|set|is|call|invoke)", "");
                name = name.isEmpty() ? name : Character.toLowerCase(name.charAt(0)) + name.substring(1);
            }
            var isMethod = kind.equals("Invoker");
            if (!(isMethod && name.equals("<init>")) && !hasMember(jar, live, name, isMethod)) {
                problem(where + ": " + mixin.name() + " @" + kind + " " + name + " not found in " + String.join(", ", simpleNames(live)));
            }
        }
    }

    private void checkAt(String where, Mixin mixin, String spec, List<Method> hits, String at) {
        var kind = Pattern.compile("(?:value\\s*=\\s*)?\"(INVOKE|FIELD|NEW|INVOKE_ASSIGN)\"").matcher(at);
        var target = Pattern.compile("target\\s*=\\s*\"([^\"]+)\"").matcher(at);
        if (!kind.find() || !target.find()) {
            return;
        }
        Matcher parts = Pattern.compile("L([\\w/$]+);([\\w$<>]+)(.*)$").matcher(target.group(1));
        if (!parts.matches()) {
            return;
        }
        var owner = parts.group(1);
        var name = parts.group(2);
        var desc = parts.group(3).replaceFirst("^:", "");
        var needle = owner + "." + name + ":" + desc;
        for (var hit : hits) {
            for (var ref : hit.refs()) {
                if (desc.isEmpty() ? ref.startsWith(owner + "." + name + ":") : ref.equals(needle)) {
                    return;
                }
            }
        }
        problem(where + ": " + mixin.name() + " " + kind.group(1) + " target " + owner.substring(owner.lastIndexOf('/') + 1) + "." + name + desc + " is not referenced in " + spec);
    }

    private static List<Method> methods(Jar jar, String target, String spec) {
        var paren = spec.indexOf('(');
        var name = paren < 0 ? spec : spec.substring(0, paren);
        var desc = paren < 0 ? "" : spec.substring(paren);
        var info = jar.get(target).orElseThrow();
        var found = new ArrayList<Method>();
        for (var method : info.methods().getOrDefault(name, List.of())) {
            if (desc.isEmpty() || method.desc().equals(desc)) {
                found.add(method);
            }
        }
        return found;
    }

    private static boolean hasMember(Jar jar, List<String> targets, String name, boolean isMethod) {
        for (var target : targets) {
            for (var info : jar.hierarchy(target)) {
                if (isMethod ? info.methods().containsKey(name) : info.fields().contains(name)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void checkConfig(File module, Map<String, Mixin> mixins) {
        var config = new File(module, "src/main/resources/fabric.mixins.json");
        if (!config.isFile()) {
            return;
        }
        var data = JsonParser.parseString(read(config)).getAsJsonObject();
        var listed = new HashSet<String>();
        for (var section : List.of("mixins", "client", "server")) {
            if (!data.has(section)) {
                continue;
            }
            for (var element : data.getAsJsonArray(section)) {
                var entry = element.getAsString();
                var simple = entry.substring(entry.lastIndexOf('.') + 1);
                listed.add(simple);
                var mixin = mixins.get(simple);
                if (mixin == null) {
                    problem(relative(module) + " fabric.mixins.json: " + section + " entry " + entry + " has no source");
                } else if (section.equals("mixins")) {
                    for (var target : mixin.targets()) {
                        if (target.startsWith("net.minecraft.client.")) {
                            problem(relative(module) + " fabric.mixins.json: " + simple + " targets client class " + target + " but is in the common list");
                        }
                    }
                }
            }
        }
        for (var mixin : mixins.values()) {
            if (!mixin.targets().isEmpty() && !listed.contains(mixin.name())) {
                problem(relative(module) + " fabric.mixins.json: " + mixin.name() + " is never registered");
            }
        }
    }

    private static Map<String, String> imports(String text) {
        var imports = new HashMap<String, String>();
        var matcher = Pattern.compile("^import\\s+([\\w.]+);", Pattern.MULTILINE).matcher(text);
        while (matcher.find()) {
            var name = matcher.group(1);
            imports.put(name.substring(name.lastIndexOf('.') + 1), name);
        }
        return imports;
    }

    /** "Outer.Inner" with Outer imported becomes "pkg.Outer$Inner". */
    private static String qualify(Map<String, String> imports, String name) {
        var head = name.split("\\.")[0];
        if (imports.containsKey(head)) {
            return imports.get(head) + name.substring(head.length()).replace('.', '$');
        }
        return name;
    }

    private static List<String> strings(String text) {
        var result = new ArrayList<String>();
        var matcher = Pattern.compile("\"([^\"]*)\"").matcher(text);
        while (matcher.find()) {
            result.add(matcher.group(1));
        }
        return result;
    }

    private static List<String> simpleNames(List<String> classes) {
        return classes.stream().map(name -> name.substring(name.lastIndexOf('.') + 1)).toList();
    }

    private static String balanced(String text, int start) {
        var depth = 0;
        for (var i = start; i < text.length(); i++) {
            var c = text.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')' && --depth == 0) {
                return text.substring(start + 1, i);
            }
        }
        return text.substring(start + 1);
    }

}
