package dev.huskuraft.universal.gradle.check;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// loaders skip entries that match nothing, so stale ones pile up silently
public abstract class AccessTransformerCheckTask extends StaticCheckTask {

    private static final List<String> FILES = List.of("META-INF/accesstransformer.cfg", "META-INF/neoforge.accesstransformer.cfg");

    record Entry(int line, String text, String owner, String member) {
    }

    @Override
    protected void check() throws Exception {
        for (var module : modules("forge", "neoforge")) {
            for (var name : FILES) {
                var cfg = new File(module, "src/main/resources/" + name);
                if (cfg.isFile()) {
                    check(module, cfg);
                }
            }
        }
    }

    private void check(File module, File cfg) throws Exception {
        var entries = parse(cfg);
        var list = property(module, "minecraft_version_list");
        var versions = list == null ? List.of(property(module, "minecraft_version")) : List.of(list.split(","));
        var stale = new LinkedHashMap<Entry, Set<String>>();
        var checked = new ArrayList<String>();
        for (var version : versions) {
            version = version.trim();
            var file = cachedMinecraftJar(version);
            if (file == null) {
                note(relative(module) + ": no cached Minecraft " + version + " jar, not checked");
                continue;
            }
            checked.add(version);
            try (var jar = new MixinCheckTask.Jar(file)) {
                for (var entry : entries) {
                    if (!exists(jar, entry)) {
                        stale.computeIfAbsent(entry, key -> new LinkedHashSet<>()).add(version);
                    }
                }
            }
        }
        for (var entry : stale.entrySet()) {
            problem(relative(cfg) + ":" + entry.getKey().line() + ": " + entry.getKey().text() + " matches nothing in Minecraft " + String.join(", ", entry.getValue()));
        }
        if (!checked.isEmpty()) {
            note(relative(cfg) + ": " + entries.size() + " entries checked against " + String.join(", ", checked));
        }
    }

    // public net.minecraft.Foo$Bar member(desc) # comment
    private static List<Entry> parse(File cfg) {
        var entries = new ArrayList<Entry>();
        var lines = read(cfg).split("\n");
        for (var i = 0; i < lines.length; i++) {
            var text = lines[i].contains("#") ? lines[i].substring(0, lines[i].indexOf('#')) : lines[i];
            text = text.trim();
            if (text.isEmpty()) {
                continue;
            }
            var parts = text.split("\\s+");
            if (parts.length < 2) {
                continue;
            }
            entries.add(new Entry(i + 1, text, parts[1].replace('.', '/'), parts.length > 2 ? parts[2] : null));
        }
        return entries;
    }

    private static boolean exists(MixinCheckTask.Jar jar, Entry entry) {
        var info = jar.get(entry.owner());
        if (info.isEmpty()) {
            return false;
        }
        var member = entry.member();
        if (member == null || member.equals("*") || member.equals("*()")) {
            return true;
        }
        var paren = member.indexOf('(');
        if (paren < 0) {
            return info.get().fields().contains(member);
        }
        var name = member.substring(0, paren);
        var descriptor = member.substring(paren);
        return info.get().methods().getOrDefault(name, List.of()).stream().anyMatch(method -> method.desc().equals(descriptor));
    }

}
