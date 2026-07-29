package dev.huskuraft.universal.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.attributes.Category
import org.gradle.api.attributes.Usage

class UniversalForgePlugin implements Plugin<Project> {

    /**
     * First data version whose Forge userdev ships official (Mojang) names at runtime, so the
     * compiled jar needs no rename. Everything older is distributed in SRG names.
     */
    static final int OFFICIAL_AT_RUNTIME_DATA_VERSION = 3837 // 1.20.5

    void apply(Project project) {

        def dataVersion = UniversalLibraryPlugin.getVersionCode(project)
        def needsRename = dataVersion < OFFICIAL_AT_RUNTIME_DATA_VERSION

        // Only the versions that actually ship SRG names pay for the renamer plugin.
        if (needsRename) {
            project.pluginManager.apply('net.minecraftforge.renamer')
        }
        project.pluginManager.apply('net.minecraftforge.gradle')

        // Mavenizer has to sit above the Forge maven or ForgeGradle fails the build, and the root
        // build.gradle already seeded 'repositories' for every project, so insert rather than add.
        project.minecraft.mavenizer(project.repositories)

        project.minecraft {
            mappings channel: project.mapping_channel, version: project.mapping_version
            // ForgeGradle 7 moved access transformers back onto the extension; they are applied to
            // every Minecraft dependency declared below.
            accessTransformers = project.files('src/main/resources/META-INF/accesstransformer.cfg')
            runs {
                configureEach {
                    workingDir.convention project.layout.projectDirectory.dir('run')

                    // Forge's own jvmArgs put bootstraplauncher on the module path, and its
                    // module-info exports nothing. The java launcher may still run a named
                    // module's main class, but Slime Launcher is the main class here and reaches
                    // BootstrapLauncher by reflection from the unnamed module, which the module
                    // system refuses: 'symbolic reference class is not accessible'. Opening the
                    // package to ALL-UNNAMED is the only way in short of patching Slime Launcher.
                    // Harmless on versions that predate the module path — an unknown module is a
                    // JVM warning, not an error.
                    jvmArgs '--add-exports', 'cpw.mods.bootstraplauncher/cpw.mods.bootstraplauncher=ALL-UNNAMED'

                    systemProperty 'forge.logging.markers', 'REGISTRIES'
                    systemProperty 'forge.logging.console.level', 'debug'
                    systemProperty 'forge.enabledGameTestNamespaces', project.mod_id
                }

                register('client')

                register('server') {
                    args '--nogui'
                }

                register('gameTestServer')
            }
        }

        def minecraft = project.minecraft.dependency("net.minecraftforge:forge:${project.minecraft_version}-${project.forge_version}")

        project.dependencies {
            implementation minecraft
            implementation('net.sf.jopt-simple:jopt-simple:5.0.4') { version { strictly '5.0.4' } }
        }

        // Mavenizer publishes the client-only libraries (LWJGL) on the java-runtime variants only,
        // because they are OS-specific, so 'implementation' alone leaves org.lwjgl.glfw off the
        // compile classpath. Resolve the same dependency for runtime and fold it back in, which
        // stays correct across Minecraft versions without pinning an LWJGL version per module.
        def clientLibraries = project.configurations.create('minecraftClientLibraries') {
            canBeConsumed = false
            canBeResolved = true
            attributes {
                attribute(Usage.USAGE_ATTRIBUTE, project.objects.named(Usage, Usage.JAVA_RUNTIME))
                attribute(Category.CATEGORY_ATTRIBUTE, project.objects.named(Category, Category.LIBRARY))
            }
        }
        project.dependencies.add(clientLibraries.name, minecraft)
        project.dependencies.add('compileOnly', project.files(clientLibraries))

        // ForgeGradle 7 has no reobf: the named -> SRG pass is the standalone renamer plugin, fed
        // the mapping file Mavenizer generated for the Minecraft dependency we declared above.
        // The task is named after its input, so this registers 'renameShadowJar', which
        // UniversalLibraryPlugin picks up as the published artifact in place of shadowJar.
        if (needsRename) {
            // Three tasks now write into build/libs, so classify the intermediates or Gradle sees
            // an unattributable output overlap and fails renameShadowJar's input validation. Same
            // shape Loom imposes on the fabric modules: jar -> dev, shadowJar -> dev-shadow.
            project.jar {
                archiveClassifier.set('dev')
            }
            project.shadowJar {
                archiveClassifier.set('dev-shadow')
            }

            project.renamer.mappings.from project.minecraft.dependency.toSrgFile
            project.renamer.classes(project.tasks.named('shadowJar')) {
                // Renamer rewrites META-INF/accesstransformer.cfg alongside the classes, so the
                // shipped AT ends up in the SRG names Forge's runtime expects below 1.20.5 even
                // though the source copy is in the official names Mavenizer needs at compile time.
                accessTransformers = true
                archiveClassifier = ''
            }
        }
    }

}
