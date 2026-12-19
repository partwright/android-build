package ink.partwright.android.build

import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.util.zip.ZipFile

/** The app plugin's settings, as `androidBuild { }` in a module's build script. */
abstract class AndroidBuildExtension {
    /** Libraries every APK must carry, as `<abi>/<file>`, e.g. `arm64-v8a/libfoo.so`. */
    abstract val requiredNativeLibs: ListProperty<String>
}

/** Fails when an APK of the variant lacks a required native library. */
@DisableCachingByDefault(because = "a check with no output; reading the APK is cheap")
abstract class CheckApkNativeLibs : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val apks: DirectoryProperty

    @get:Input
    abstract val required: ListProperty<String>

    @TaskAction
    fun check() {
        val files = apks.get().asFile.listFiles { f -> f.extension == "apk" }.orEmpty()
        if (files.isEmpty()) throw GradleException("no APK in ${apks.get().asFile}")
        for (apk in files) {
            val missing = ZipFile(apk).use { zip -> required.get().filter { zip.getEntry("lib/$it") == null } }
            if (missing.isNotEmpty()) {
                throw GradleException(
                    "${apk.name} lacks $missing: the build that writes them into jniLibs did not run"
                )
            }
        }
    }
}

// jniLibs is often gitignored and built by a script: a checkout that skipped it packages an APK
// that installs fine and dies on the first load, so assemble and install refuse it.
internal fun Project.checkNativeLibs(extension: AndroidBuildExtension) {
    extensions.getByType(ApplicationAndroidComponentsExtension::class.java).onVariants { variant ->
        val required = extension.requiredNativeLibs.get()
        if (required.isEmpty()) return@onVariants
        val name = variant.name.replaceFirstChar(Char::uppercase)
        val check = tasks.register("check${name}ApkNativeLibs", CheckApkNativeLibs::class.java) {
            apks.set(variant.artifacts.get(SingleArtifact.APK))
            this.required.set(required)
        }
        tasks.matching { it.name == "assemble$name" || it.name == "install$name" }
            .configureEach { dependsOn(check) }
    }
}
