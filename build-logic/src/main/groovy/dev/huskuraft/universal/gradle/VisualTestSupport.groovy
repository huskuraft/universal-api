package dev.huskuraft.universal.gradle

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.Sync

/**
 * Wires the cross-version visual test harness in {@code visual-test/} into a loader module.
 *
 * <p>The harness is spliced in as plain sources, the same way {@code universal.devMods} splices a
 * consumer in, so it never reaches a published jar. Everything it does goes through the common
 * API, except for a handful of calls with no API equivalent (open a world, take a screenshot,
 * hide the HUD), which come from {@code visual-test/versions/vNNNN}: the newest one at or below the
 * module's data version, the same convention the {@code plugins/} variants use.
 *
 * <p>It is switched on by {@code -Puniversal.visualTest[=mode]}, or by asking for any task whose
 * name contains {@code visualTest}, so {@code ./gradlew visualTest} needs no extra flag.
 */
class VisualTestSupport {

    static final String PROPERTY = 'universal.visualTest'

    /** The template world every module opens, and the name it is saved under. */
    static final String WORLD = 'visual-test'

    static boolean isEnabled(Project project) {
        if (project.findProperty(PROPERTY) != null) {
            return true
        }
        return project.gradle.startParameter.taskNames.any { it.toLowerCase(Locale.ROOT).contains('visualtest') }
    }

    /** {@code run} takes the screenshots; {@code bootstrap} (1.17.1 only) recreates the template world. */
    static String getMode(Project project) {
        def value = project.findProperty(PROPERTY)?.toString()
        return value == null || value.isEmpty() || value == 'true' ? 'run' : value
    }

    static File getRoot(Project project) {
        return project.rootProject.file('visual-test')
    }

    static File getHooksDir(Project project, int dataVersion) {
        def versions = new File(getRoot(project), 'versions').listFiles()?.findAll { it.directory && it.name ==~ /v\d+/ } ?: []
        def match = versions.findAll { it.name.substring(1).toInteger() <= dataVersion }.max { it.name.substring(1).toInteger() }
        if (match == null) {
            throw new GradleException("No visual-test/versions/vNNNN at or below data version ${dataVersion}")
        }
        return new File(match, 'src/main/java')
    }

    static void configureSources(Project project, int dataVersion) {
        def root = getRoot(project)
        project.sourceSets.main.java.srcDir(new File(root, 'src/main/java'))
        project.sourceSets.main.java.srcDir(getHooksDir(project, dataVersion))
        project.processResources {
            from new File(root, 'src/main/resources')
        }
    }

    /**
     * Prepares a fresh run directory before {@code runTaskName}, and copies its results to
     * {@code build/visual-test/<loader>/vNNNN} afterwards for {@code visualTestReport}.
     */
    static void configureRun(Project project, int dataVersion, String runTaskName, File runDir) {
        def root = getRoot(project)
        def mode = getMode(project)
        def module = "${project.loader_name}/v${dataVersion}"

        def prepare = project.tasks.register('prepareVisualTest') {
            group = 'visual test'
            description = 'Resets the visual test run directory from visual-test/template.'
            doLast {
                project.delete(new File(runDir, 'visual-test'))
                project.delete(new File(runDir, "saves/${WORLD}"))
                project.copy {
                    from new File(root, 'template')
                    into runDir
                    if (mode == 'bootstrap') {
                        exclude 'saves/**'
                    }
                }
            }
        }

        def collect = project.tasks.register('collectVisualTest', Sync) {
            group = 'visual test'
            description = "Copies the screenshots of ${module} to build/visual-test."
            from new File(runDir, 'visual-test')
            into project.rootProject.layout.buildDirectory.dir("visual-test/${module}")
        }

        def saveTemplate = project.tasks.register('saveVisualTestTemplate', Copy) {
            group = 'visual test'
            description = 'Stores the world the bootstrap run created as the visual test template.'
            from new File(runDir, "saves/${WORLD}/level.dat")
            into new File(root, "template/saves/${WORLD}")
        }

        project.tasks.matching { it.name == runTaskName }.configureEach { task ->
            task.group = 'visual test'
            task.dependsOn prepare
            task.finalizedBy(mode == 'bootstrap' ? saveTemplate : collect)
            // A crash or timeout still leaves a result.json behind; the report shows it instead
            // of one module stopping the whole matrix.
            if (task.hasProperty('ignoreExitValue')) {
                task.ignoreExitValue = true
            }
            // The harness quits the game itself and has its own watchdog, but neither exists when
            // the mod fails to load: the client then sits on an error or title screen for good.
            task.timeout = java.time.Duration.ofMinutes(2)
        }
    }

}
