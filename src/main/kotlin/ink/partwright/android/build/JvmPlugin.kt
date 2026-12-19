package ink.partwright.android.build

import org.gradle.api.Plugin
import org.gradle.api.Project

/** A Kotlin JVM module: Kotlin JVM, the catalog's JVM target, JUnit 5. */
class JvmPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("org.jetbrains.kotlin.jvm")
        project.pinJvmTarget(Catalog(project).jvmTarget, jdkRelease = true)
        project.useJUnitPlatform()
    }
}
