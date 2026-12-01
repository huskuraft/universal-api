package dev.huskuraft.universal.gradle

import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.jvm.toolchain.JavaLanguageVersion

class UniversalLibraryPlugin implements Plugin<Project> {

    static int getVersionCode(Project project) {
        return project.name.replace('v', '').toInteger()
    }

    /** First data version that ships unobfuscated and requires Java 25 (26.1 Snapshot 1). */
    static final int UNOBFUSCATED_DATA_VERSION = 4764

    static JavaVersion getJavaVersion(int dataVersion) {
        switch (dataVersion) {
            case 0000..2503: return JavaVersion.VERSION_1_8
            case 2504..2680: return JavaVersion.VERSION_11
            case 2681..2833: return JavaVersion.VERSION_17 // JavaVersion.VERSION_16
            case 2834..3800: return JavaVersion.VERSION_17
            case 3801..4763: return JavaVersion.VERSION_21
            default: return JavaVersion.VERSION_25
        }
    }

    /** Minecraft 26.1+ is shipped unobfuscated, so no mapping/remapping step is involved. */
    static boolean isUnobfuscated(int dataVersion) {
        return dataVersion >= UNOBFUSCATED_DATA_VERSION
    }

    /**
     * Sibling mod checkouts whose sources are compiled into the loader modules for dogfooding
     * during development, configured via the comma-separated 'universal.devMods' property.
     *
     * Paths are resolved against the root project and silently skipped when missing, and the
     * mods are consumed as plain source directories rather than Gradle projects, so neither
     * settings.gradle nor the mod's own build script is involved. That keeps universal-api
     * buildable on its own, without a hard dependency on any of its consumers.
     */
    static List<File> getDevModRoots(Project project) {
        // The visual test harness is the client entrance for its runs, and only one entrance can
        // be loaded; its screenshots are also meant to show the API, not a consumer.
        if (VisualTestSupport.isEnabled(project)) {
            return []
        }
        def paths = project.findProperty('universal.devMods')
        if (!paths) {
            return []
        }
        return paths.toString().split(',')
            .collect { it.trim() }
            .findAll { !it.isEmpty() }
            .collect { project.rootProject.file(it) }
            .findAll { it.directory }
    }

    void apply(Project project) {
        project.pluginManager.apply('java-library')
        project.pluginManager.apply('maven-publish')
        project.pluginManager.apply('com.gradleup.shadow')
        project.group = "dev.huskuraft.universal"

        def dataVersion = getVersionCode(project)

        project.ext {
            minecraft_version_earliest = "${project.minecraft_version_list}".split(",")[0]
            if (project.loader_name == 'fabric' || project.loader_name == 'quilt') {
                minecraft_version_range = ">=${project.minecraft_version_earliest}-"
            }
            if (project.loader_name == 'forge' || project.loader_name == 'neoforge') {
                minecraft_version_range = "[${project.minecraft_version_earliest},)"
            }
            forge_version_range = "[0,)"
            neoforge_version_range = "[0,)"
            loader_version_range = "[0,)"
            mapping_channel = "official"
            mapping_version = project.minecraft_version

            mod_id = 'universal'
            mod_version = project.version
            mod_authors = 'Huskuraft'
            mod_name = 'Universal API'
            mod_license = 'LGPLv3'
            mod_description = ''
            mod_display_url = 'https://github.com/huskuraft/universal-api'
            mod_sources_url = 'https://github.com/huskuraft/universal-api'
            mod_issues_url = 'https://github.com/huskuraft/universal-api/issues'

        }

        project.dependencies {
            // Not 'shadow': the loader jars are libraries that a consumer fuses with common-api,
            // so common-api must stay on the classpath without being bundled. Its default variant
            // is already the relocated shadowJar (see common-api/build.gradle).
            implementation project.project(':common')
            compileOnly 'com.google.code.findbugs:jsr305:3.0.2'

            annotationProcessor 'com.google.auto.service:auto-service:1.1.1'
            compileOnly 'com.google.auto.service:auto-service:1.1.1'
        }

        // Dev mod sources are compiled into this module and may use the optional integration APIs,
        // so those go on the classpath only when a dev mod is actually spliced in. The loader
        // module's own sources must never reference them — that is the whole point of plugins/.
        if (!getDevModRoots(project).isEmpty()) {
            project.dependencies.add('implementation', project.project(':plugins:ftb-chunks:plugin'))
            project.dependencies.add('implementation', project.project(':plugins:open-pac:plugin'))
        }

        project.base {
            archivesName = "${project.loader_name}-api-${project.minecraft_version}"
        }

        project.java {
            withSourcesJar()
            sourceCompatibility = getJavaVersion(dataVersion)
            targetCompatibility = getJavaVersion(dataVersion)

            toolchain {
                languageVersion = JavaLanguageVersion.of(getJavaVersion(dataVersion).getMajorVersion())
            }

        }

        def devModRoots = getDevModRoots(project)

        project.sourceSets.main.java {
            devModRoots.each { srcDir new File(it, 'src/main/java') }
        }

        if (VisualTestSupport.isEnabled(project)) {
            VisualTestSupport.configureSources(project, dataVersion)
        }

        // Which extra source trees are spliced in. A change makes compileJava recompile from a
        // clean output: incrementally, AutoService merges into the existing META-INF/services
        // files, so a dev mod or the visual test harness that was dropped would stay listed and
        // fail the next launch with a ClassNotFoundException.
        def splicedSources = (devModRoots.collect { it.absolutePath } + (VisualTestSupport.isEnabled(project) ? [VisualTestSupport.getHooksDir(project, dataVersion).absolutePath] : [])).join(File.pathSeparator)
        project.tasks.named('compileJava') {
            inputs.property('universal.splicedSources', splicedSources)
        }

        project.processResources {

            duplicatesStrategy = DuplicatesStrategy.INCLUDE

            devModRoots.each { from new File(it, 'src/main/resources') }

            filesMatching(['fabric.mod.json', 'META-INF/mods.toml', 'META-INF/neoforge.mods.toml', 'pack.mcmeta']) {
                expand project.properties
            }
        }

        project.jar {
            manifest {
                attributes([
                    'Specification-Title'     : project.mod_id,
                    'Specification-Vendor'    : project.mod_authors,
                    'Specification-Version'   : '1',
                    'Implementation-Title'    : project.name,
                    'Implementation-Version'  : project.jar.archiveVersion,
                    'Implementation-Vendor'   : '',
                    'Implementation-Timestamp': new Date().format("yyyy-MM-dd'T'HH:mm:ssZ")
                ])
            }
        }

        project.shadowJar {
            configurations = [project.configurations.shadow]
            mergeServiceFiles()
            dependencies {
                exclude dependency('com.google.code.findbugs:jsr305')
            }
            relocate 'dev.huskuraft.universal.vanilla', "dev.huskuraft.universal.${project.loader_name}"

            archiveClassifier.set('')
        }

        project.pluginManager.apply([
            'fabric'  : UniversalFabricPlugin.class,
            'quilt'   : UniversalQuiltPlugin.class,
            'forge'   : UniversalForgePlugin.class,
            'neoforge': UniversalNeoForgePlugin.class
        ]["${project.loader_name}"])


        // Unobfuscated Minecraft (26.1+) has no remapJar task, the shadowJar is already final.
        // Forge below 1.20.5 still ships SRG names, and ForgeGradle 7 replaced reobf with the
        // renamer plugin, so UniversalForgePlugin registers 'renameShadowJar' for those versions.
        def outputJar = project.loader_name == 'fabric' && !isUnobfuscated(dataVersion)
            ? project.tasks.remapJar
            : project.tasks.findByName('renameShadowJar') ?: project.tasks.shadowJar

        project.artifacts {
            archives(outputJar)
        }

        project.publishing {
            publications {
                maven(MavenPublication) {
                    artifactId = "${project.loader_name}-api"
                    artifact(outputJar) {
                        classifier "v${dataVersion}"
                    }
                }
            }
        }

    }

}
