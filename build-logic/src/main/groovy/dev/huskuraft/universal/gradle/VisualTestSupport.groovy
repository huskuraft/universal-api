package dev.huskuraft.universal.gradle

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.Sync

// splices visual-test/ into a loader module, see AGENTS.md
class VisualTestSupport {

    static final String PROPERTY = 'universal.visualTest'

    static final String WORLD = 'visual-test'

    static boolean isEnabled(Project project) {
        if (project.findProperty(PROPERTY) != null) {
            return true
        }
        return project.gradle.startParameter.taskNames.any { it.toLowerCase(Locale.ROOT).contains('visualtest') }
    }

    // run takes the screenshots, bootstrap (1.17.1) recreates the template world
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
            // a crash or timeout still leaves a result.json for the report
            if (task.hasProperty('ignoreExitValue')) {
                task.ignoreExitValue = true
            }
            // the harness never starts if the mod fails to load
            task.timeout = java.time.Duration.ofMinutes(2)
        }
    }

}
