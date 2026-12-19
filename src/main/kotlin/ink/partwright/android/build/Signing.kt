package ink.partwright.android.build

import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.Project

/** The Gradle property that turns signing off; its value is what the builder is told to do instead. */
internal const val EXTERNAL_SIGNING = "ink.partwright.android.build.externalSigning"

// A machine whose real keys live elsewhere (a signing service, an app on the device) must never sign:
// AGP would make a debug keystore of its own, and an APK under that key fails to update the
// installed app. Unsigned APKs cannot be installed by mistake.
internal fun Project.signExternally() {
    val hint = providers.gradleProperty(EXTERNAL_SIGNING).orNull?.trim()?.takeIf { it.isNotEmpty() } ?: return
    val components = extensions.getByType(ApplicationAndroidComponentsExtension::class.java)
    components.finalizeDsl { android ->
        android.defaultConfig.signingConfig = null
        android.buildTypes.configureEach { signingConfig = null }
        android.productFlavors.configureEach { signingConfig = null }
    }
    components.onVariants { variant ->
        val apks = variant.artifacts.get(SingleArtifact.APK)
        val variantName = variant.name
        val name = variantName.replaceFirstChar(Char::uppercase)
        tasks.matching { it.name == "assemble$name" }.configureEach {
            doLast {
                logger.warn("$variantName APKs in ${apks.get().asFile} are unsigned ($EXTERNAL_SIGNING): $hint")
            }
        }
    }
}
