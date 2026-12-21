import org.gradle.plugin.compatibility.compatibility

plugins {
    `kotlin-dsl`
    alias(libs.plugins.plugin.publish)
}

group = "ink.partwright"
version = "0.4.0"

// AGP and Kotlin come from the app that applies these plugins; the tests put them on the classpath.
val testedPlugins = configurations.create("testedPlugins")

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    testedPlugins(libs.android.gradle.plugin)
    testedPlugins(libs.kotlin.gradle.plugin)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
}

tasks.pluginUnderTestMetadata { pluginClasspath.from(testedPlugins) }

tasks.test {
    useJUnitPlatform()
    // Each test builds a small Android project: minutes, not seconds.
    maxParallelForks = (Runtime.getRuntime().availableProcessors() - 2).coerceAtLeast(1)
}

val repo = "https://github.com/partwright/android-build"

gradlePlugin {
    website = repo
    vcsUrl = repo
    plugins {
        create("app") {
            id = "ink.partwright.android.build.app"
            implementationClass = "ink.partwright.android.build.AppPlugin"
            displayName = "Android application convention"
            description = "Applies the Android application plugin with SDK levels and the JVM target " +
                "read from the version catalog, JUnit 5 for unit tests, and fails an APK that lacks " +
                "a native library the app requires."
            tags = listOf("android", "convention")
            compatibility { features { configurationCache = true } }
        }
        create("library") {
            id = "ink.partwright.android.build.library"
            implementationClass = "ink.partwright.android.build.LibraryPlugin"
            displayName = "Android library convention"
            description = "Applies the Android library plugin with SDK levels and the JVM target " +
                "read from the version catalog, and JUnit 5 for unit tests."
            tags = listOf("android", "convention")
            compatibility { features { configurationCache = true } }
        }
        create("jvm") {
            id = "ink.partwright.android.build.jvm"
            implementationClass = "ink.partwright.android.build.JvmPlugin"
            displayName = "Kotlin JVM module convention"
            description = "Applies Kotlin JVM with bytecode and JDK API pinned to the catalog's JVM " +
                "target, whatever JDK runs Gradle, and JUnit 5 for tests."
            tags = listOf("kotlin", "jvm", "convention")
            compatibility { features { configurationCache = true } }
        }
    }
}
