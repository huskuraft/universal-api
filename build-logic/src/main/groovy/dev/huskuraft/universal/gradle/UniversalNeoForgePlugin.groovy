package dev.huskuraft.universal.gradle


import org.gradle.api.Plugin
import org.gradle.api.Project

class UniversalNeoForgePlugin implements Plugin<Project> {
    void apply(Project project) {

        project.pluginManager.apply('net.neoforged.gradle.userdev')

        project.dependencies {
            implementation "net.neoforged:neoforge:${project.neo_version}"
            implementation('net.sf.jopt-simple:jopt-simple:5.0.4') { version { strictly '5.0.4' } }
        }

        project.accessTransformers {
            file('src/main/resources/META-INF/neoforge.accesstransformer.cfg')
        }
        project.runs {
            configureEach {
                workingDirectory project.file('run')
                systemProperty 'forge.logging.markers', 'REGISTRIES'
                systemProperty 'forge.logging.console.level', 'debug'
                systemProperty 'neoforge.disableGlValidation', 'true'
            }

            client {
                systemProperty 'forge.enabledGameTestNamespaces', project.mod_id
            }

            server {
                systemProperty 'forge.enabledGameTestNamespaces', project.mod_id
                programArgument '--nogui'
            }

            gameTestServer {
                systemProperty 'forge.enabledGameTestNamespaces', project.mod_id
            }
        }

        if (VisualTestSupport.isEnabled(project)) {
            def dataVersion = UniversalLibraryPlugin.getVersionCode(project)
            // A client run under its own name and directory, so the template options.txt and world
            // never touch run/. NeoGradle infers a run's type from its name unless told otherwise.
            project.runs {
                visualTest {
                    runType 'client'
                    workingDirectory project.file('run-visual')
                    systemProperty VisualTestSupport.PROPERTY, VisualTestSupport.getMode(project)
                    systemProperty "${VisualTestSupport.PROPERTY}.module", "${project.loader_name}/v${dataVersion}"
                    programArguments '--width', '854', '--height', '480'
                }
            }
            VisualTestSupport.configureRun(project, dataVersion, 'runVisualTest', project.file('run-visual'))
        }

    }

}
