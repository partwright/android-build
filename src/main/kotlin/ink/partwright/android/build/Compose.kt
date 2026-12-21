package ink.partwright.android.build

import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.android.build.api.variant.Variant
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** The Compose BOM's coordinates, without the version the app's catalog names. */
internal const val COMPOSE_BOM = "androidx.compose:compose-bom"

/** Off-BOM modules a failure names before it says how many more there are. */
private const val SHOWN = 5

/** Fails when a classpath resolves a module the Compose BOM lists at another version than the BOM's. */
@DisableCachingByDefault(because = "a check with no output, reading graphs the build resolves anyway")
abstract class CheckComposeVersions : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val bom: ConfigurableFileCollection

    @get:Input
    abstract val bomVersion: Property<String>

    @get:Input
    abstract val classpaths: ListProperty<String>

    @get:Internal
    abstract val graphs: ListProperty<ResolvedComponentResult>

    @TaskAction
    fun check() {
        val pinned = pins(bom.singleFile)
        val off = classpaths.get().zip(graphs.get()).flatMap { (classpath, root) ->
            root.dependencies().mapNotNull { id ->
                val want = pinned["${id.group}:${id.module}"] ?: return@mapNotNull null
                if (id.version == want) null else "$classpath: ${id.group}:${id.module} ${id.version}, the BOM has $want"
            }
        }.distinct()
        if (off.isEmpty()) return
        val more = if (off.size > SHOWN) "\n  and ${off.size - SHOWN} more" else ""
        throw GradleException(
            "Compose off $COMPOSE_BOM:${bomVersion.get()} (composeBom in the catalog): code compiled " +
                "against one Compose and run on another fails at run time, not build time.\n  " +
                off.take(SHOWN).joinToString("\n  ") + more
        )
    }

    private fun ResolvedComponentResult.dependencies(): Set<ModuleComponentIdentifier> {
        val seen = mutableSetOf<ResolvedComponentResult>()
        val queue = ArrayDeque(listOf(this))
        while (queue.isNotEmpty()) {
            val next = queue.removeFirst()
            if (!seen.add(next)) continue
            next.dependencies.filterIsInstance<ResolvedDependencyResult>()
                .forEach { queue.add(it.selected) }
        }
        return seen.mapNotNull { it.id as? ModuleComponentIdentifier }.toSet()
    }

    private fun pins(pom: File): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(pom)
        val deps = doc.getElementsByTagName("dependency")
        return (0 until deps.length).associate { i ->
            val dep = deps.item(i) as Element
            fun text(tag: String) = dep.getElementsByTagName(tag).item(0).textContent.trim()
            "${text("groupId")}:${text("artifactId")}" to text("version")
        }
    }
}

// One Compose per app: the catalog's BOM goes on every module, and each variant's classpaths must
// resolve to it, or a library compiled against an older Compose crashes in an app that runs a newer.
internal fun Project.pinCompose(catalog: Catalog, onVariants: ((Variant) -> Unit) -> Unit) {
    val version = catalog.text(Key.COMPOSE_BOM) ?: return
    dependencies.add("implementation", dependencies.platform("$COMPOSE_BOM:$version"))
    val bom = configurations.detachedConfiguration(dependencies.create("$COMPOSE_BOM:$version@pom"))
    onVariants { variant ->
        val name = variant.name.replaceFirstChar(Char::uppercase)
        val check = tasks.register("check${name}ComposeVersions", CheckComposeVersions::class.java) {
            this.bom.from(bom)
            bomVersion.set(version)
            val configs = listOf(variant.compileConfiguration, variant.runtimeConfiguration)
            classpaths.set(configs.map { it.name })
            configs.forEach { graphs.add(it.incoming.resolutionResult.rootComponent) }
        }
        tasks.matching { it.name == "pre${name}Build" }.configureEach { dependsOn(check) }
    }
}

internal fun Project.pinAppCompose(catalog: Catalog) = pinCompose(catalog) { callback ->
    extensions.getByType(ApplicationAndroidComponentsExtension::class.java).onVariants { callback(it) }
}

internal fun Project.pinLibraryCompose(catalog: Catalog) = pinCompose(catalog) { callback ->
    extensions.getByType(LibraryAndroidComponentsExtension::class.java).onVariants { callback(it) }
}
