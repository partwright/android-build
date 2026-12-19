package ink.partwright.android.build

import org.gradle.api.Project
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/** Pins Kotlin's and Java's output to [target], whichever JDK runs the build. */
internal fun Project.pinJvmTarget(target: Int, jdkRelease: Boolean) {
    tasks.withType(KotlinJvmCompile::class.java).configureEach {
        compilerOptions.jvmTarget.set(JvmTarget.fromTarget(target.toString()))
        // The JDK API too: a newer JDK's methods would compile and fail on the phone's runtime.
        if (jdkRelease) compilerOptions.freeCompilerArgs.add("-Xjdk-release=$target")
    }
    if (jdkRelease) tasks.withType(JavaCompile::class.java).configureEach { options.release.set(target) }
}

internal fun Project.useJUnitPlatform() {
    tasks.withType(Test::class.java).configureEach { useJUnitPlatform() }
}
