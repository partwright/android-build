package ink.partwright.android.build

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension

/** The version catalog an app keeps its numbers in. */
internal const val CATALOG = "libs"

/** Bytecode and JDK API level when the catalog names none: what the phone's JDK 21 and AGP both take. */
internal const val DEFAULT_JVM_TARGET = 17

/** The catalog's version keys these plugins read. */
internal enum class Key(val id: String) {
    COMPILE_SDK("compileSdk"),
    COMPILE_SDK_MINOR("compileSdkMinor"),
    MIN_SDK("minSdk"),
    TARGET_SDK("targetSdk"),
    JVM_TARGET("jvmTarget"),
    COMPOSE_BOM("composeBom"),
}

/** Reads whole-number versions from the app's catalog, failing with the key to add. */
internal class Catalog(private val project: Project) {
    private val catalog: VersionCatalog? =
        project.extensions.findByType(VersionCatalogsExtension::class.java)?.find(CATALOG)?.orElse(null)

    fun text(key: Key): String? = catalog?.findVersion(key.id)?.orElse(null)?.requiredVersion

    fun optional(key: Key): Int? {
        val text = text(key) ?: return null
        return text.toIntOrNull()
            ?: throw GradleException("Version '${key.id}' in the '$CATALOG' catalog is '$text', not a whole number.")
    }

    fun required(key: Key): Int = optional(key) ?: throw GradleException(
        "${project.path} needs version '${key.id}' in the '$CATALOG' catalog " +
            "(gradle/libs.versions.toml, [versions]).",
    )

    val jvmTarget: Int get() = optional(Key.JVM_TARGET) ?: DEFAULT_JVM_TARGET
}
