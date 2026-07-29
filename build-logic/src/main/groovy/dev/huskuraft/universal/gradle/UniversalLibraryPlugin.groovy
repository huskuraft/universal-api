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
     * Path of the `third-party/<integration>` stub variant that applies to `dataVersion`.
     *
     * The stubs mirror Minecraft types in their signatures, so each integration keeps one variant
     * per era, in a directory named after the lowest data version it covers (e.g. `v4764` for the
     * 26.1+ `Identifier` rename). The highest variant not above `dataVersion` wins, which keeps
     * the selector and the directory layout from drifting apart.
     */
    static String getStubPath(Project project, String integration) {
        def dir = new File(project.rootDir, "third-party/$integration")
        def variants = (dir.listFiles() ?: new File[0])
            .findAll { it.directory && it.name ==~ /v\d+/ }
            .collect { it.name.substring(1).toInteger() }
        def dataVersion = getVersionCode(project)
        def match = variants.findAll { it <= dataVersion }.max()
        if (match == null) {
            throw new IllegalStateException(
                "No '$integration' stub covers data version $dataVersion; found $variants in $dir")
        }
        return ":third-party:$integration:v$match"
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

        // The shadowed variant, where night-config is relocated to
        // dev.huskuraft.universal.api.nightconfig. Dev mod sources are compiled against the same
        // view that ships at runtime, so their imports resolve. Transitives are dropped because
        // the shadowJar already embeds them under the relocated package.
        def commonApi = project.dependencies.project(
            path: ':common-api',
            configuration: 'shadowRuntimeElements'
        )
        commonApi.transitive = false

        project.dependencies {
            // Not 'shadow': the loader jars are libraries that a consumer fuses with common-api,
            // so common-api must stay on the classpath without being bundled.
            implementation commonApi
            compileOnly project.project(getStubPath(project, 'ftb-chunks-api'))
            compileOnly project.project(getStubPath(project, 'open-pac-api'))
            compileOnly 'com.google.code.findbugs:jsr305:3.0.2'

            annotationProcessor 'com.google.auto.service:auto-service:1.1.1'
            compileOnly 'com.google.auto.service:auto-service:1.1.1'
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
        def outputJar = project.loader_name == 'fabric' && !isUnobfuscated(dataVersion)
            ? project.tasks.remapJar
            : project.tasks.shadowJar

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
