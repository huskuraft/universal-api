package dev.huskuraft.universal.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project

class UniversalFabricPlugin implements Plugin<Project> {
    void apply(Project project) {

        def dataVersion = UniversalLibraryPlugin.getVersionCode(project)
        def unobfuscated = UniversalLibraryPlugin.isUnobfuscated(dataVersion)

        // Minecraft 26.1+ ships unobfuscated: the plain 'net.fabricmc.fabric-loom' plugin does
        // not remap Minecraft or mods, so there are no mappings and no remapJar task.
        if (unobfuscated) {
            project.pluginManager.apply('net.fabricmc.fabric-loom')
        } else {
            project.pluginManager.apply('net.fabricmc.fabric-loom-remap')
        }

        project.repositories {
            mavenCentral()
            maven {
                name = 'Fabric'
                url = 'https://maven.fabricmc.net/'
            }
            maven {
                name = 'Quilt'
                url = 'https://maven.quiltmc.org/repository/release'
            }
        }

        project.dependencies {
            minecraft "com.mojang:minecraft:${project.minecraft_version}"

            if (unobfuscated) {
                implementation "net.fabricmc.fabric-api:fabric-api:${project.fabric_version}"
                implementation "net.fabricmc:fabric-loader:${project.fabric_loader_version}"

                compileOnly "org.quiltmc:quilt-loader:${project.quilt_loader_version}"
            } else {
                mappings project.loom.officialMojangMappings() // reserved for fabric loom

                modImplementation "net.fabricmc.fabric-api:fabric-api:${project.fabric_version}"
                modImplementation "net.fabricmc:fabric-loader:${project.fabric_loader_version}"

                modCompileOnly "org.quiltmc:quilt-loader:${project.quilt_loader_version}"
            }


        }

        project.jar {
        }

        if (unobfuscated) {
            // No remap step, the shadowJar (with the vanilla -> fabric relocation) is the final jar.
            project.shadowJar {
                archiveClassifier.set('')
            }
        } else {
            project.shadowJar {
                archiveClassifier.set('dev-shadow')
                finalizedBy project.remapJar
            }

            project.remapJar {
                dependsOn project.shadowJar
                inputFile = project.shadowJar.archiveFile
            }
        }

        project.loom {
            accessWidenerPath = project.file("src/main/resources/fabric.accesswidener")
            if (!unobfuscated) {
                mixin {
                    add(project.sourceSets.main, 'fabric.refmap.json')
                }
            }
        }

        if (VisualTestSupport.isEnabled(project)) {
            // Its own run directory, so the template options.txt and world never touch run/.
            project.loom.runs.register('visualTest') {
                client()
                runDir('run-visual')
                ideConfigGenerated(false)
                property(VisualTestSupport.PROPERTY, VisualTestSupport.getMode(project))
                property("${VisualTestSupport.PROPERTY}.module", "${project.loader_name}/v${dataVersion}")
                programArgs('--width', '854', '--height', '480')
            }
            VisualTestSupport.configureRun(project, dataVersion, 'runVisualTest', project.file('run-visual'))
        }

    }

}
