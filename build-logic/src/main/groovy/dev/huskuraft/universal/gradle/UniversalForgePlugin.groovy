package dev.huskuraft.universal.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.attributes.Category
import org.gradle.api.attributes.Usage
import org.gradle.api.file.RelativePath
import org.gradle.api.tasks.Sync

class UniversalForgePlugin implements Plugin<Project> {

    /**
     * First data version whose Forge userdev ships official (Mojang) names at runtime, so the
     * compiled jar needs no rename. Everything older is distributed in SRG names.
     */
    static final int OFFICIAL_AT_RUNTIME_DATA_VERSION = 3837 // 1.20.5

    /** First data version (1.20.2) whose Forge dev runs need classes and resources in one folder. */
    static final int MERGED_OUTPUT_DATA_VERSION = 3578

    /** First data version (1.20.3) whose Forge dev runs start from ForgeBootstrap and the plain classpath. */
    static final int FORGE_BOOTSTRAP_DATA_VERSION = 3698

    /** First data version whose Minecraft pins an LWJGL new enough to carry macOS arm64 natives. */
    static final int LWJGL_ARM64_DATA_VERSION = 3105 // 1.19

    /** LWJGL added macOS arm64 natives in 3.3.0; this is the version substituted in below. */
    static final String LWJGL_ARM64_VERSION = '3.3.3'

    static final List<String> LWJGL_MODULES = [
        'lwjgl', 'lwjgl-jemalloc', 'lwjgl-openal', 'lwjgl-opengl', 'lwjgl-glfw', 'lwjgl-stb', 'lwjgl-tinyfd'
    ]

    static boolean isMac() {
        return System.getProperty('os.name', '').toLowerCase().contains('mac')
    }

    static boolean isMacArm64() {
        return isMac() && System.getProperty('os.arch', '') in ['aarch64', 'arm64']
    }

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

                register('client') {
                    // GLFW has to own the first thread on macOS, and Forge's runs.json does not ask
                    // for it — the vanilla launcher adds it. Client only: the flag is a hard error
                    // on JVMs that do not recognise it, and the server never touches GLFW.
                    if (isMac()) {
                        jvmArgs '-XstartOnFirstThread'
                    }
                }

                register('server') {
                    args '--nogui'
                }

                register('gameTestServer')
            }
        }

        // Forge up to 1.20.1 is told which folders form a dev mod by MOD_CLASSES from its runs.json.
        // 1.20.2's runs.json dropped it (see below), and 1.20.3+ (ForgeBootstrap) makes every
        // classpath folder a module of its own, so build/classes and build/resources split the mod
        // in two ("constructed 0 mods"). Forge's MDK compiles both into one folder for the same
        // reason; the jars are unchanged, they package the source set's output either way.
        if (dataVersion >= MERGED_OUTPUT_DATA_VERSION) {
            def output = project.layout.buildDirectory.dir('sourceSets/main').get().asFile
            project.sourceSets.main.output.resourcesDir = output
            project.sourceSets.main.java.destinationDirectory.set(output)
            if (dataVersion < FORGE_BOOTSTRAP_DATA_VERSION) {
                // 1.20.2's loader still reads MOD_CLASSES (modid%%path), but its runs.json, unlike
                // 1.20.1's, no longer sets it, so ForgeGradle passes nothing and the mod is never
                // found. Set it on the run tasks directly.
                project.tasks.withType(org.gradle.api.tasks.JavaExec).matching { it.name ==~ /run[A-Z]\w*/ }.configureEach {
                    environment('MOD_CLASSES', "${project.mod_id}%%${output.absolutePath}")
                }
            }
        }

        if (VisualTestSupport.isEnabled(project)) {
            // ForgeGradle 7 takes a run's launch configuration from Forge's runs.json by the run's
            // name, so a run called anything but 'client' has no main class and cannot start.
            // Visual test mode reconfigures 'client' itself instead, and 'runVisualTest' runs it.
            def runDir = project.file('run-visual')
            project.minecraft.runs.named('client') {
                workingDir.set(runDir)
                systemProperty VisualTestSupport.PROPERTY, VisualTestSupport.getMode(project)
                systemProperty "${VisualTestSupport.PROPERTY}.module", "${project.loader_name}/v${dataVersion}"
                args '--width', '854', '--height', '480'
            }
            project.tasks.register('runVisualTest') {
                group = 'visual test'
                description = 'Runs the visual test client (the reconfigured runClient).'
                dependsOn 'runClient'
            }
            VisualTestSupport.configureRun(project, dataVersion, 'runClient', runDir)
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

        // Minecraft pins LWJGL 3.2.x until 1.19, and LWJGL had no macOS arm64 natives until 3.3.0,
        // so on Apple Silicon runClient dies in RenderSystem's initialiser with an
        // UnsatisfiedLinkError naming an 'incompatible architecture'. That is not a Forge problem —
        // vanilla 1.17.1 cannot run there either, which is why Mojang's launcher puts that era
        // through Rosetta. Substituting a newer LWJGL is the alternative. It does reach the compile
        // classpath, so the jar is in principle host-dependent, but MinecraftWindow is the only
        // class here that touches LWJGL and it uses GLFW constants whose values did not move: its
        // bytecode still matches the pre-ForgeGradle-7 published jar exactly. Re-check that if this
        // ever covers more than the dev run.
        if (isMacArm64() && dataVersion < LWJGL_ARM64_DATA_VERSION) {
            // Not a resolutionStrategy: the run's Minecraft classpath — the legacyClassPath.file
            // ModLauncher actually builds the game classloader from — comes out of a *detached*
            // configuration (MinecraftDependencyImpl.selfConfig) that no configuration-level rule
            // can reach. A component metadata rule rewrites the Forge module itself, so every
            // resolution of it agrees.
            project.dependencies.components.withModule('net.minecraftforge:forge') { details ->
                details.allVariants {
                    withDependencies { dependencies ->
                        dependencies.each { dependency ->
                            if (dependency.group == 'org.lwjgl') {
                                dependency.version { require LWJGL_ARM64_VERSION }
                            }
                        }
                    }
                }
            }

            // The forced version alone still resolves the 'natives-macos' classifier, which stays
            // x86_64; arm64 dylibs live under a classifier of their own. Putting that jar on the
            // classpath is not enough either — Forge boots LWJGL in the module layer, where it
            // never sees it — so unpack the dylibs and hand LWJGL the directory instead. They are
            // pinned to the version forced above because LWJGL refuses a natives/classes mismatch.
            def natives = project.configurations.create('lwjglMacArm64Natives') {
                canBeConsumed = false
                canBeResolved = true
                transitive = false
            }
            LWJGL_MODULES.each { module ->
                project.dependencies.add(natives.name, "org.lwjgl:${module}:${LWJGL_ARM64_VERSION}:natives-macos-arm64")
            }

            def nativesDir = project.layout.buildDirectory.dir('lwjgl-natives-macos-arm64')
            def extractNatives = project.tasks.register('extractLwjglMacArm64Natives', Sync) {
                from(project.provider { natives.collect { project.zipTree(it) } }) {
                    include 'macos/arm64/org/lwjgl/**'
                    includeEmptyDirs = false
                    eachFile { it.relativePath = new RelativePath(true, it.name) }
                }
                into nativesDir
            }

            project.tasks.matching { it.name ==~ /run[A-Z]\w*/ }.configureEach {
                dependsOn extractNatives
            }

            // Every LWJGL with arm64 natives bundles GLFW 3.4, which reports glfwSetWindowIcon as
            // GLFW error 65548 ("Regular windows do not have icons on macOS"). Minecraft below
            // 1.19 sets the icon while its window-creation error handler is installed, so the
            // window never opens. GLFW 3.3 would ignore the call, but these LWJGL versions require
            // 3.4 functions. 'universal.glfwLibrary' points LWJGL at a GLFW 3.4 build whose macOS
            // icon function is a no-op instead (Prism Launcher's "use system GLFW").
            def glfwLibrary = project.findProperty('universal.glfwLibrary')
            if (glfwLibrary) {
                project.minecraft.runs.configureEach {
                    systemProperty 'org.lwjgl.glfw.libname', project.file(glfwLibrary).absolutePath
                }
            } else {
                project.tasks.matching { it.name ==~ /run(Client|VisualTest)/ }.configureEach {
                    doFirst {
                        logger.warn("Minecraft ${project.minecraft_version} cannot open its window on Apple Silicon with the stock GLFW " +
                            "(GLFW error 65548). Set universal.glfwLibrary to a patched GLFW; see AGENTS.md, 'Forge 1.17.1-1.18.2 on Apple Silicon'.")
                    }
                }
            }

            project.minecraft.runs.configureEach {
                systemProperty 'org.lwjgl.librarypath', nativesDir.get().asFile.absolutePath
            }
        }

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
