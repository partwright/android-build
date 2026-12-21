package ink.partwright.android.build

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.CompileSdkSpec
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project

/** An Android app: SDK levels, JVM target and Compose BOM from the catalog, JUnit 5, required native libraries, external signing. */
class AppPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("com.android.application")
        val catalog = Catalog(project)
        val java = JavaVersion.toVersion(catalog.jvmTarget)
        project.extensions.configure(ApplicationExtension::class.java) {
            compileSdk { fromCatalog(catalog) }
            defaultConfig.minSdk = catalog.required(Key.MIN_SDK)
            defaultConfig.targetSdk = catalog.required(Key.TARGET_SDK)
            compileOptions.sourceCompatibility = java
            compileOptions.targetCompatibility = java
            testOptions.unitTests.all { it.useJUnitPlatform() }
        }
        project.pinJvmTarget(catalog.jvmTarget, jdkRelease = false)
        project.pinAppCompose(catalog)
        project.checkNativeLibs(project.extensions.create("androidBuild", AndroidBuildExtension::class.java))
        project.signExternally()
    }
}

/** An Android library: SDK levels, JVM target and Compose BOM from the catalog, JUnit 5 for unit tests. */
class LibraryPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("com.android.library")
        val catalog = Catalog(project)
        val java = JavaVersion.toVersion(catalog.jvmTarget)
        project.extensions.configure(LibraryExtension::class.java) {
            compileSdk { fromCatalog(catalog) }
            defaultConfig.minSdk = catalog.required(Key.MIN_SDK)
            compileOptions.sourceCompatibility = java
            compileOptions.targetCompatibility = java
            testOptions.unitTests.all { it.useJUnitPlatform() }
        }
        project.pinJvmTarget(catalog.jvmTarget, jdkRelease = false)
        project.pinLibraryCompose(catalog)
    }
}

private fun CompileSdkSpec.fromCatalog(catalog: Catalog) {
    val major = catalog.required(Key.COMPILE_SDK)
    val minor = catalog.optional(Key.COMPILE_SDK_MINOR)
    version = if (minor == null) release(major) else release(major) { minorApiLevel = minor }
}
