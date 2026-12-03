package dev.huskuraft.universal.gradle.check;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import com.google.gson.JsonParser;

/**
 * The integration bridges under {@code plugins/} compile against hand-written stubs of FTB
 * Chunks' and Open Parties and Claims' APIs ({@code src/stub/java}), never against the real mods,
 * so the build cannot tell whether a stub still matches upstream. A stub that drifted still
 * compiles, and the bridge then throws a {@link LinkageError} in game the first time it reaches
 * the drifted member. {@code Entrance.findPlugin} only absorbs that while the plugin is being
 * created; a later call such as {@code getClaimManager()} or a claim lookup crashes.
 *
 * <p>So every reference a bridge's published jar makes into upstream is resolved against the real
 * releases: classes, methods by exact descriptor and invoke kind, fields, and the constants javac
 * inlined from the stubs. A loader module takes the newest variant at or below its data version
 * within its obfuscation era, so a 26.1 module uses the 26.2 variant (AGENTS.md), and every
 * Minecraft version in that module's {@code minecraft_version_list} is checked against the oldest
 * and newest upstream release for it.
 *
 * <p>FTB releases come from maven.ftb.dev, together with FTB Library and FTB Teams, which part of
 * its API lives in; Open PAC's come from Modrinth. Jars are cached under
 * {@code ~/.gradle/caches/universal-static-check/plugins}. Needs the plugin jars built.
 */
public abstract class PluginApiCheckTask extends StaticCheckTask {

    private static final List<String> UPSTREAM = List.of("dev/ftb/", "xaero/");
    private static final List<String> LOADERS = List.of("fabric", "forge", "neoforge");
    private static final int UNOBFUSCATED_DATA_VERSION = 4764;

    record Variant(String integration, String loader, int dataVersion, boolean unobfuscated, File dir) {
    }

    /** One reference from a bridge class into upstream. {@code name} is null for a class reference. */
    record Ref(String from, int opcode, String owner, String name, String descriptor, boolean isInterface) {

        String describe() {
            if (name == null) {
                return "class " + owner;
            }
            var kind = switch (opcode) {
                case Opcodes.INVOKESTATIC -> "invokestatic";
                case Opcodes.INVOKEVIRTUAL -> "invokevirtual";
                case Opcodes.INVOKEINTERFACE -> "invokeinterface";
                case Opcodes.INVOKESPECIAL -> "invokespecial";
                case Opcodes.GETSTATIC, Opcodes.PUTSTATIC -> "static field";
                default -> "field";
            };
            return kind + " " + owner + "." + name + (isField() ? ":" : "") + descriptor;
        }

        boolean isField() {
            return opcode == Opcodes.GETSTATIC || opcode == Opcodes.PUTSTATIC || opcode == Opcodes.GETFIELD || opcode == Opcodes.PUTFIELD;
        }
    }

    record ClassInfo(int access, String superName, List<String> interfaces, Map<String, Integer> methods, Map<String, Integer> fields, Map<String, Object> constants) {

        boolean isInterface() {
            return (access & Opcodes.ACC_INTERFACE) != 0;
        }
    }

    record Artifact(String url, String path) {
    }

    record Release(String name, List<Artifact> artifacts) {
    }

    /** Issue -> the Minecraft versions and releases it shows up in. */
    private final Map<String, Set<String>> findings = new TreeMap<>();
    private final Map<String, Map<String, List<String>>> ftbLines = new HashMap<>();
    private List<com.google.gson.JsonObject> modrinth;

    @Override
    protected void check() throws Exception {
        var variants = variants();
        if (variants.isEmpty()) {
            problem("no plugin variants found under plugins/");
            return;
        }
        var groups = new LinkedHashMap<String, List<Variant>>();
        for (var variant : variants) {
            groups.computeIfAbsent(variant.integration() + "/" + variant.loader(), key -> new ArrayList<>()).add(variant);
        }
        for (var group : groups.values()) {
            for (var entry : served(group, group.get(0).loader()).entrySet()) {
                checkVariant(entry.getKey(), entry.getValue());
            }
        }
        findings.forEach((issue, where) -> problem(issue + " — on " + String.join(", ", where)));
    }

    /** Which Minecraft versions each variant serves, through the loader modules that use it. */
    private Map<Variant, Map<String, String>> served(List<Variant> group, String loader) {
        var result = new LinkedHashMap<Variant, Map<String, String>>();
        for (var module : modules(loader)) {
            var list = property(module, "minecraft_version_list");
            if (list == null) {
                continue;
            }
            var dataVersion = dataVersion(module);
            var unobfuscated = dataVersion >= UNOBFUSCATED_DATA_VERSION;
            var era = group.stream().filter(variant -> variant.unobfuscated() == unobfuscated).toList();
            if (era.isEmpty()) {
                note(loader + "/" + module.getName() + ": no " + group.get(0).integration() + " variant for its era");
                continue;
            }
            var pick = era.get(0);
            for (var variant : era) {
                if (variant.dataVersion() <= dataVersion) {
                    pick = variant;
                }
            }
            for (var version : list.split(",")) {
                result.computeIfAbsent(pick, key -> new TreeMap<>(LoaderApiCheckTask::compareVersions)).put(version.trim(), loader + "/" + module.getName());
            }
        }
        return result;
    }

    private void checkVariant(Variant variant, Map<String, String> versions) throws Exception {
        var where = relative(variant.dir());
        var jar = productionJar(variant);
        if (jar == null) {
            problem(where + ": no jar in build/libs; build it first");
            return;
        }
        var refs = references(jar);
        var constants = stubConstants(variant);
        var guards = guards(variant);
        var checked = new ArrayList<String>();
        var absent = new ArrayList<String>();
        var remarks = new TreeMap<String, Set<String>>();
        for (var entry : versions.entrySet()) {
            var minecraft = entry.getKey();
            var releases = releases(variant, minecraft);
            if (releases.isEmpty()) {
                absent.add(minecraft);
                continue;
            }
            for (var release : releases) {
                var index = index(release);
                var at = minecraft + " (" + release.name() + ")";
                for (var ref : refs) {
                    var guard = guard(ref, guards);
                    if (guard != null && !index.containsKey(guard)) {
                        remarks.computeIfAbsent("guarded by " + guard + ", which is absent here; not loaded", key -> new LinkedHashSet<>()).add(at);
                        continue;
                    }
                    var issue = resolve(ref, index);
                    if (issue != null) {
                        findings.computeIfAbsent(where + ": " + issue, key -> new LinkedHashSet<>()).add(at);
                    }
                }
                var quiet = new TreeSet<String>();
                for (var constant : constants.entrySet()) {
                    var issue = compareConstant(constant.getKey(), constant.getValue(), index, quiet);
                    if (issue != null) {
                        findings.computeIfAbsent(where + ": " + issue, key -> new LinkedHashSet<>()).add(at);
                    }
                }
                quiet.forEach(remark -> remarks.computeIfAbsent(remark, key -> new LinkedHashSet<>()).add(at));
                checked.add(at);
            }
        }
        note(where + " (used by " + String.join(", ", new TreeSet<>(versions.values())) + "): " + refs.size() + " upstream reference(s) and "
                + constants.size() + " inlined constant(s), checked against " + checked.size() + " release(s): " + String.join(", ", checked));
        if (!absent.isEmpty()) {
            note(where + ": no upstream release for Minecraft " + String.join(", ", absent) + " (nothing to break there)");
        }
        var minimum = property(variant.dir(), "plugin_min_version");
        if (minimum != null) {
            note(where + ": releases older than plugin_min_version=" + minimum + " are not supported, so not checked");
        }
        remarks.forEach((remark, at) -> note(where + ": " + remark + " — on " + String.join(", ", at)));
    }

    // --- the bridges ---------------------------------------------------------------------------

    private List<Variant> variants() {
        var result = new ArrayList<Variant>();
        var integrations = new File(root(), "plugins").listFiles(File::isDirectory);
        if (integrations == null) {
            return result;
        }
        Arrays.sort(integrations);
        for (var integration : integrations) {
            for (var loader : LOADERS) {
                var dirs = new File(integration, loader).listFiles(file -> file.isDirectory() && file.getName().matches("v\\d+") && new File(file, "src/main").isDirectory());
                if (dirs == null) {
                    continue;
                }
                Arrays.sort(dirs, Comparator.comparingInt(StaticCheckTask::dataVersion));
                for (var dir : dirs) {
                    result.add(new Variant(integration.getName(), loader, dataVersion(dir), Boolean.parseBoolean(property(dir, "unobfuscated")), dir));
                }
            }
        }
        return result;
    }

    /** The jar that ships: remapJar's on obfuscated Fabric, shadowJar's elsewhere. */
    private static File productionJar(Variant variant) {
        var files = new File(variant.dir(), "build/libs").listFiles(file -> file.getName().endsWith(".jar")
                && !file.getName().endsWith("-sources.jar") && !file.getName().endsWith("-dev.jar") && !file.getName().endsWith("-dev-shadow.jar"));
        return files == null || files.length != 1 ? null : files[0];
    }

    /**
     * plugin_guards: comma-separated {@code <bridge class>:<upstream class>} pairs, the bridge class
     * by simple binary name (relocation changes its package), the upstream one as an internal name.
     * The bridge promises to load such a class only when the upstream class exists, so on releases
     * without it the class's references cannot break anything; on releases with it they are checked
     * in full.
     */
    private static Map<String, String> guards(Variant variant) {
        var guards = new HashMap<String, String>();
        var value = property(variant.dir(), "plugin_guards");
        if (value != null) {
            for (var pair : value.split(",")) {
                var parts = pair.trim().split(":");
                if (parts.length == 2) {
                    guards.put(parts[0].trim(), parts[1].trim());
                }
            }
        }
        return guards;
    }

    /** The upstream class guarding the reference's bridge class, or null if it is not guarded. */
    private static String guard(Ref ref, Map<String, String> guards) {
        var simple = ref.from().substring(ref.from().lastIndexOf('/') + 1);
        return guards.get(simple);
    }

    private static boolean upstream(String internalName) {
        return internalName != null && UPSTREAM.stream().anyMatch(internalName::startsWith);
    }

    private static Set<Ref> references(File jar) throws IOException {
        var refs = new LinkedHashSet<Ref>();
        try (var zip = new ZipFile(jar)) {
            for (var entry : zip.stream().filter(entry -> entry.getName().endsWith(".class")).toList()) {
                try (var input = zip.getInputStream(entry)) {
                    collect(input, refs);
                }
            }
        }
        return refs;
    }

    private static void collect(InputStream input, Set<Ref> refs) throws IOException {
        new ClassReader(input).accept(new ClassVisitor(Opcodes.ASM9) {
            private String self;

            private void type(Type type) {
                switch (type.getSort()) {
                    case Type.ARRAY -> type(type.getElementType());
                    case Type.OBJECT -> {
                        if (upstream(type.getInternalName())) {
                            refs.add(new Ref(self, 0, type.getInternalName(), null, null, false));
                        }
                    }
                    case Type.METHOD -> {
                        type(type.getReturnType());
                        for (var argument : type.getArgumentTypes()) {
                            type(argument);
                        }
                    }
                    default -> {
                    }
                }
            }

            private void handle(Handle handle) {
                var opcode = switch (handle.getTag()) {
                    case Opcodes.H_INVOKESTATIC -> Opcodes.INVOKESTATIC;
                    case Opcodes.H_INVOKEVIRTUAL -> Opcodes.INVOKEVIRTUAL;
                    case Opcodes.H_INVOKEINTERFACE -> Opcodes.INVOKEINTERFACE;
                    case Opcodes.H_GETFIELD -> Opcodes.GETFIELD;
                    case Opcodes.H_PUTFIELD -> Opcodes.PUTFIELD;
                    case Opcodes.H_GETSTATIC -> Opcodes.GETSTATIC;
                    case Opcodes.H_PUTSTATIC -> Opcodes.PUTSTATIC;
                    default -> Opcodes.INVOKESPECIAL;
                };
                member(opcode, handle.getOwner(), handle.getName(), handle.getDesc(), handle.isInterface());
            }

            private void member(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                type(Type.getType(descriptor));
                if (upstream(owner)) {
                    refs.add(new Ref(self, opcode, owner, name, descriptor, isInterface));
                }
            }

            private void constant(Object value) {
                if (value instanceof Type type) {
                    type(type);
                } else if (value instanceof Handle handle) {
                    handle(handle);
                }
            }

            @Override
            public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
                self = name;
                if (upstream(superName)) {
                    refs.add(new Ref(self, 0, superName, null, null, false));
                }
                for (var face : interfaces == null ? new String[0] : interfaces) {
                    if (upstream(face)) {
                        refs.add(new Ref(self, 0, face, null, null, false));
                    }
                }
            }

            @Override
            public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                type(Type.getType(descriptor));
                return null;
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                type(Type.getMethodType(descriptor));
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                        if (owner.startsWith("[")) {
                            type(Type.getType(owner));
                            return;
                        }
                        member(opcode, owner, name, descriptor, isInterface);
                    }

                    @Override
                    public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                        member(opcode, owner, name, descriptor, false);
                    }

                    @Override
                    public void visitTypeInsn(int opcode, String type) {
                        type(type.startsWith("[") ? Type.getType(type) : Type.getObjectType(type));
                    }

                    @Override
                    public void visitLdcInsn(Object value) {
                        constant(value);
                    }

                    @Override
                    public void visitMultiANewArrayInsn(String descriptor, int dimensions) {
                        type(Type.getType(descriptor));
                    }

                    @Override
                    public void visitTryCatchBlock(org.objectweb.asm.Label start, org.objectweb.asm.Label end, org.objectweb.asm.Label handler, String type) {
                        if (type != null) {
                            type(Type.getObjectType(type));
                        }
                    }

                    @Override
                    public void visitInvokeDynamicInsn(String name, String descriptor, Handle bootstrap, Object... arguments) {
                        type(Type.getMethodType(descriptor));
                        for (var argument : arguments) {
                            constant(argument);
                        }
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
    }

    /**
     * Constants javac copied out of the stubs into the bridge: nothing in the bytecode points back
     * at them, so a changed upstream value would go unnoticed. Only those the bridge source names.
     */
    private Map<String, Object> stubConstants(Variant variant) throws IOException {
        var result = new TreeMap<String, Object>();
        var stub = new File(variant.dir(), "build/classes/java/stub");
        var main = new File(variant.dir(), "src/main/java");
        if (!stub.isDirectory() || !main.isDirectory()) {
            return result;
        }
        var source = new StringBuilder();
        try (var files = Files.walk(main.toPath())) {
            for (var path : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                source.append(read(path.toFile()));
            }
        }
        try (var files = Files.walk(stub.toPath())) {
            for (var path : files.filter(p -> p.toString().endsWith(".class")).toList()) {
                var relative = stub.toPath().relativize(path).toString().replace(File.separatorChar, '/');
                var name = relative.substring(0, relative.length() - ".class".length());
                var simple = name.substring(name.lastIndexOf('/') + 1).replace('$', '.');
                try (var input = Files.newInputStream(path)) {
                    for (var constant : read(input).constants().entrySet()) {
                        if (Pattern.compile("\\b" + Pattern.quote(simple + "." + constant.getKey()) + "\\b").matcher(source).find()) {
                            result.put(name + "." + constant.getKey(), constant.getValue());
                        }
                    }
                }
            }
        }
        return result;
    }

    // --- resolution --------------------------------------------------------------------------

    /** Null when the reference links against the release, else what breaks. */
    private static String resolve(Ref ref, Map<String, ClassInfo> index) {
        var owner = index.get(ref.owner());
        if (owner == null) {
            return missingClass(ref.owner()); // one finding per class, not one per member of it
        }
        if (ref.name() == null) {
            return (owner.access() & Opcodes.ACC_PUBLIC) == 0 ? ref.describe() + ": class is not public" : null;
        }
        switch (ref.opcode()) {
            case Opcodes.INVOKEINTERFACE -> {
                if (!owner.isInterface()) {
                    return ref.describe() + ": " + ref.owner() + " is a class, not an interface";
                }
            }
            case Opcodes.INVOKEVIRTUAL -> {
                if (owner.isInterface()) {
                    return ref.describe() + ": " + ref.owner() + " is an interface, not a class";
                }
            }
            case Opcodes.INVOKESTATIC, Opcodes.INVOKESPECIAL -> {
                if (owner.isInterface() != ref.isInterface()) {
                    return ref.describe() + ": " + ref.owner() + " is " + (owner.isInterface() ? "an interface" : "a class") + " now";
                }
            }
            default -> {
            }
        }
        var key = key(ref.name(), ref.descriptor(), ref.isField());
        var outside = new TreeSet<String>();
        Integer access = null;
        for (var info : hierarchy(ref.owner(), index, outside)) {
            var members = ref.isField() ? info.fields() : info.methods();
            if (members.containsKey(key)) {
                access = members.get(key);
                break;
            }
        }
        if (access == null) {
            for (var type : outside) {
                if (declaredByJdk(type, ref)) {
                    return null;
                }
            }
            return ref.describe() + ": no such " + (ref.isField() ? "field" : "method") + similar(ref, index);
        }
        var isStatic = (access & Opcodes.ACC_STATIC) != 0;
        var wantsStatic = ref.opcode() == Opcodes.INVOKESTATIC || ref.opcode() == Opcodes.GETSTATIC || ref.opcode() == Opcodes.PUTSTATIC;
        if (isStatic != wantsStatic) {
            return ref.describe() + ": is " + (isStatic ? "static" : "an instance member") + " upstream";
        }
        if ((access & Opcodes.ACC_PUBLIC) == 0) {
            return ref.describe() + ": is not public upstream";
        }
        return null;
    }

    /** Methods are keyed name + descriptor (the descriptor starts with '('), fields name:descriptor. */
    private static String key(String name, String descriptor, boolean field) {
        return field ? name + ":" + descriptor : name + descriptor;
    }

    /** Upstream members of the same name, to show what the descriptor became. */
    private static String similar(Ref ref, Map<String, ClassInfo> index) {
        var prefix = ref.name() + (ref.isField() ? ":" : "(");
        var found = new TreeSet<String>();
        for (var info : hierarchy(ref.owner(), index, new TreeSet<>())) {
            for (var member : (ref.isField() ? info.fields() : info.methods()).keySet()) {
                if (member.startsWith(prefix)) {
                    found.add(member);
                }
            }
        }
        return found.isEmpty() ? "" : " (upstream has " + String.join(", ", found) + ")";
    }

    /** The class and its upstream supertypes, nearest first; supertypes outside upstream go to {@code outside}. */
    private static List<ClassInfo> hierarchy(String name, Map<String, ClassInfo> index, Set<String> outside) {
        var result = new ArrayList<ClassInfo>();
        var pending = new ArrayList<>(List.of(name));
        var seen = new java.util.HashSet<String>();
        while (!pending.isEmpty()) {
            var next = pending.remove(0);
            if (!seen.add(next)) {
                continue;
            }
            var info = index.get(next);
            if (info == null) {
                outside.add(next);
                continue;
            }
            result.add(info);
            if (info.superName() != null) {
                pending.add(info.superName());
            }
            pending.addAll(info.interfaces());
        }
        if (result.stream().anyMatch(ClassInfo::isInterface)) {
            outside.add("java/lang/Object");
        }
        return result;
    }

    /** Members an upstream type inherits from the JDK (Object, Record, Enum), checked on this JVM. */
    private static boolean declaredByJdk(String type, Ref ref) {
        if (!type.startsWith("java/")) {
            return false;
        }
        try {
            var clazz = Class.forName(type.replace('/', '.'), false, ClassLoader.getPlatformClassLoader());
            for (var current = clazz; current != null; current = current.getSuperclass()) {
                if (ref.isField()) {
                    for (var field : current.getDeclaredFields()) {
                        if (field.getName().equals(ref.name()) && Type.getDescriptor(field.getType()).equals(ref.descriptor())) {
                            return true;
                        }
                    }
                } else {
                    for (var method : current.getDeclaredMethods()) {
                        if (method.getName().equals(ref.name()) && Type.getMethodDescriptor(method).equals(ref.descriptor())) {
                            return true;
                        }
                    }
                }
            }
        } catch (ClassNotFoundException e) {
            return false;
        }
        return false;
    }

    private static String missingClass(String name) {
        return "class " + name + " does not exist";
    }

    /**
     * Null when the value javac inlined matches upstream. A constant upstream lacks breaks nothing
     * (the value is in the bridge already), so that only goes to {@code remarks}.
     */
    private static String compareConstant(String key, Object value, Map<String, ClassInfo> index, Set<String> remarks) {
        var dot = key.lastIndexOf('.');
        var owner = index.get(key.substring(0, dot));
        var name = key.substring(dot + 1);
        if (owner == null) {
            return missingClass(key.substring(0, dot));
        }
        if (!owner.constants().containsKey(name)) {
            remarks.add("inlined constant " + key + " (\"" + value + "\") has no upstream counterpart");
            return null;
        }
        var upstream = owner.constants().get(name);
        return upstream.equals(value) ? null : "inlined constant " + key + " is \"" + value + "\" in the stub but \"" + upstream + "\" upstream";
    }

    // --- upstream jars -----------------------------------------------------------------------

    private final Map<Release, Map<String, ClassInfo>> indexes = new HashMap<>();

    private Map<String, ClassInfo> index(Release release) throws Exception {
        if (!indexes.containsKey(release)) {
            var index = new HashMap<String, ClassInfo>();
            for (var artifact : release.artifacts()) {
                var file = cached(artifact.url(), "plugins/" + artifact.path());
                try (var input = Files.newInputStream(file.toPath())) {
                    scan(input, index, 0);
                }
            }
            indexes.put(release, index);
        }
        return indexes.get(release);
    }

    /** Upstream classes of a jar and the jars nested in it (Fabric's META-INF/jars, Forge's jarjar). */
    private static void scan(InputStream jar, Map<String, ClassInfo> index, int depth) throws IOException {
        var zip = new ZipInputStream(jar);
        for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
            var name = entry.getName();
            if (name.endsWith(".class") && upstream(name)) {
                var info = read(new ByteArrayInputStream(zip.readAllBytes()));
                index.putIfAbsent(name.substring(0, name.length() - ".class".length()), info);
            } else if (name.endsWith(".jar") && depth < 2) {
                scan(new ByteArrayInputStream(zip.readAllBytes()), index, depth + 1);
            }
        }
    }

    private static ClassInfo read(InputStream input) throws IOException {
        var header = new Object[3];
        var interfaces = new ArrayList<String>();
        var methods = new HashMap<String, Integer>();
        var fields = new HashMap<String, Integer>();
        var constants = new HashMap<String, Object>();
        new ClassReader(input).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public void visit(int version, int access, String name, String signature, String superName, String[] ifaces) {
                header[0] = access;
                header[1] = superName;
                if (ifaces != null) {
                    interfaces.addAll(List.of(ifaces));
                }
            }

            @Override
            public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                fields.put(key(name, descriptor, true), access);
                if (value != null && (access & Opcodes.ACC_STATIC) != 0 && (access & Opcodes.ACC_FINAL) != 0) {
                    constants.put(name, value);
                }
                return null;
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                methods.put(key(name, descriptor, false), access);
                return null;
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return new ClassInfo((Integer) header[0], (String) header[1], interfaces, methods, fields, constants);
    }

    /** The oldest and the newest upstream release for one Minecraft version, if any. */
    private List<Release> releases(Variant variant, String minecraft) throws Exception {
        return switch (variant.integration()) {
            case "ftb-chunks" -> ftbReleases(variant.loader(), minecraft, property(variant.dir(), "plugin_min_version"));
            case "open-pac" -> modrinthReleases("open-parties-and-claims", variant.loader(), minecraft);
            default -> {
                note(relative(variant.dir()) + ": unknown integration, add its upstream source to " + getClass().getSimpleName());
                yield List.of();
            }
        };
    }

    /** {@code minimum} is the variant's plugin_min_version: the oldest FTB Chunks release it supports. */
    private List<Release> ftbReleases(String loader, String minecraft, String minimum) throws Exception {
        var chunks = ftbLine("ftb-chunks-" + loader, minecraft).stream()
                .filter(version -> minimum == null || LoaderApiCheckTask.compareVersions(version, minimum) >= 0)
                .toList();
        if (chunks.isEmpty()) {
            return List.of();
        }
        var library = ftbLine("ftb-library-" + loader, minecraft);
        var teams = ftbLine("ftb-teams-" + loader, minecraft);
        var result = new ArrayList<Release>();
        for (var newest : chunks.size() == 1 ? List.of(true) : List.of(false, true)) {
            var artifacts = new ArrayList<Artifact>();
            var name = new StringBuilder();
            for (var entry : List.of(Map.entry("ftb-chunks-" + loader, chunks), Map.entry("ftb-library-" + loader, library), Map.entry("ftb-teams-" + loader, teams))) {
                if (entry.getValue().isEmpty()) {
                    continue;
                }
                var version = newest ? entry.getValue().get(entry.getValue().size() - 1) : entry.getValue().get(0);
                var file = entry.getKey() + "-" + version + ".jar";
                artifacts.add(new Artifact("https://maven.ftb.dev/releases/dev/ftb/mods/" + entry.getKey() + "/" + version + "/" + file, "ftb/" + file));
                name.append(name.isEmpty() ? "" : " + ").append(entry.getKey().replace("-" + loader, "")).append(' ').append(version);
            }
            result.add(new Release(name.toString(), artifacts));
        }
        return result;
    }

    /** An FTB artifact's releases for a Minecraft version, oldest first; snapshots excluded. */
    private List<String> ftbLine(String artifact, String minecraft) throws Exception {
        if (!ftbLines.containsKey(artifact)) {
            var lines = new HashMap<String, List<String>>();
            String xml;
            try {
                xml = new String(fetch("https://maven.ftb.dev/releases/dev/ftb/mods/" + artifact + "/maven-metadata.xml"), StandardCharsets.UTF_8);
            } catch (IOException e) {
                xml = ""; // no such artifact, e.g. ftb-chunks-forge has no NeoForge-era builds
            }
            var matcher = Pattern.compile("<version>([^<]+)</version>").matcher(xml);
            while (matcher.find()) {
                var version = matcher.group(1);
                var line = ftbMinecraft(version);
                if (line != null && !version.contains("SNAPSHOT")) {
                    lines.computeIfAbsent(line, key -> new ArrayList<>()).add(version);
                }
            }
            lines.values().forEach(list -> list.sort(LoaderApiCheckTask::compareVersions));
            ftbLines.put(artifact, lines);
        }
        return ftbLines.get(artifact).getOrDefault(minecraft, List.of());
    }

    /** 2101.1.24 -> 1.21.1, 1900.3.8 -> 1.19, 26.1.2.11 -> 26.1.2. */
    static String ftbMinecraft(String version) {
        if (version.matches("\\d{4}\\..*")) {
            var minor = Integer.parseInt(version.substring(2, 4));
            return "1." + Integer.parseInt(version.substring(0, 2)) + (minor == 0 ? "" : "." + minor);
        }
        var parts = version.split("[.\\-]");
        if (parts.length >= 4 && parts[0].matches("\\d{2}")) {
            return parts[0] + "." + parts[1] + (parts[2].equals("0") ? "" : "." + parts[2]);
        }
        return null;
    }

    private List<Release> modrinthReleases(String project, String loader, String minecraft) throws Exception {
        if (modrinth == null) {
            var json = new String(fetch("https://api.modrinth.com/v2/project/" + project + "/version"), StandardCharsets.UTF_8);
            modrinth = new ArrayList<>();
            JsonParser.parseString(json).getAsJsonArray().forEach(element -> modrinth.add(element.getAsJsonObject()));
        }
        var matching = modrinth.stream()
                .filter(version -> contains(version.getAsJsonArray("loaders"), loader) && contains(version.getAsJsonArray("game_versions"), minecraft))
                .sorted(Comparator.comparing(version -> version.get("date_published").getAsString()))
                .toList();
        if (matching.isEmpty()) {
            return List.of();
        }
        var picks = matching.size() == 1 ? List.of(matching.get(0)) : List.of(matching.get(0), matching.get(matching.size() - 1));
        var result = new ArrayList<Release>();
        for (var version : picks) {
            var files = version.getAsJsonArray("files");
            var file = files.get(0).getAsJsonObject();
            for (var element : files) {
                if (element.getAsJsonObject().get("primary").getAsBoolean()) {
                    file = element.getAsJsonObject();
                }
            }
            var filename = file.get("filename").getAsString();
            result.add(new Release(project + " " + version.get("version_number").getAsString(), List.of(new Artifact(file.get("url").getAsString(), "modrinth/" + project + "/" + filename))));
        }
        return result;
    }

    private static boolean contains(com.google.gson.JsonArray array, String value) {
        for (var element : array) {
            if (element.getAsString().equals(value)) {
                return true;
            }
        }
        return false;
    }

}
