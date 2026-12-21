package ink.partwright.android.build

import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.DataInputStream
import java.io.File

/** Builds a small app, library and JVM module with the three plugins and checks what they set. */
class ConventionTest {
    @TempDir lateinit var dir: File

    private val catalog = """
        [versions]
        compileSdk = "37"
        compileSdkMinor = "1"
        minSdk = "28"
        targetSdk = "35"
    """.trimIndent()

    private fun write(path: String, text: String) = File(dir, path).apply { parentFile.mkdirs() }.writeText(text)

    private fun project(catalog: String) {
        write("settings.gradle.kts", """
            dependencyResolutionManagement { repositories { google(); mavenCentral() } }
            include(":app", ":lib", ":jvm")
        """.trimIndent())
        write("gradle/libs.versions.toml", catalog)
        write("gradle.properties", "android.useAndroidX=true\norg.gradle.configuration-cache=true\n")
        write("app/build.gradle.kts", """
            plugins { id("ink.partwright.android.build.app") }
            android { namespace = "test.app" }
            val sdk = "${'$'}{android.compileSdk}.${'$'}{android.compileSdkMinor} " +
                "${'$'}{android.defaultConfig.minSdk} ${'$'}{android.defaultConfig.targetSdk}"
            tasks.register("sdk") { val text = sdk; doLast { println("SDK " + text) } }
        """.trimIndent())
        write("app/src/main/AndroidManifest.xml", "<manifest />\n")
        write("lib/build.gradle.kts", """
            plugins { id("ink.partwright.android.build.library") }
            android { namespace = "test.lib" }
            dependencies {
                testImplementation(platform("org.junit:junit-bom:5.11.3"))
                testImplementation("org.junit.jupiter:junit-jupiter")
                testRuntimeOnly("org.junit.platform:junit-platform-launcher")
            }
        """.trimIndent())
        write("lib/src/main/kotlin/test/lib/Lib.kt", "package test.lib\n\nfun twice(x: Int) = x * 2\n")
        write("lib/src/test/kotlin/test/lib/LibTest.kt", """
            package test.lib
            import org.junit.jupiter.api.Assertions.assertEquals
            import org.junit.jupiter.api.Test
            class LibTest { @Test fun doubles() = assertEquals(4, twice(2)) }
        """.trimIndent())
        write("jvm/build.gradle.kts", """plugins { id("ink.partwright.android.build.jvm") }""")
        write("jvm/src/main/kotlin/test/jvm/Jvm.kt", "package test.jvm\n\nclass Jvm\n")
    }

    private fun runner(vararg args: String) =
        GradleRunner.create().withProjectDir(dir).withPluginClasspath().withArguments(*args, "--stacktrace")

    @Test
    fun `sets SDK levels, JUnit 5 and the JVM target from the catalog`() {
        project(catalog)
        val out = runner(":app:sdk", ":app:assembleDebug", ":lib:testDebugUnitTest", ":jvm:classes").build().output

        assertTrue(out.contains("SDK 37.1 28 35"), out)
        val report = File(dir, "lib/build/test-results/testDebugUnitTest").listFiles()!!.single { it.extension == "xml" }
        assertTrue(report.readText().contains("tests=\"1\""), "JUnit 5 test not run: ${report.readText()}")
        val major = DataInputStream(File(dir, "jvm/build/classes/kotlin/main/test/jvm/Jvm.class").inputStream())
            .use { it.skipBytes(6); it.readUnsignedShort() }
        assertEquals(JAVA_17_CLASS_MAJOR, major)
    }

    @Test
    fun `names the catalog key a module lacks`() {
        project(catalog.lines().filterNot { it.startsWith("minSdk") }.joinToString("\n"))
        val out = runner("help").buildAndFail().output

        assertTrue(out.contains("needs version 'minSdk' in the 'libs' catalog (gradle/libs.versions.toml"), out)
    }

    @Test
    fun `refuses an APK without a required native library`() {
        project(catalog)
        File(dir, "app/build.gradle.kts").appendText(
            "\nandroidBuild { requiredNativeLibs.add(\"arm64-v8a/libneeded.so\") }\n"
        )
        val out = runner(":app:assembleDebug").buildAndFail().output
        assertTrue(out.contains("app-debug.apk lacks [arm64-v8a/libneeded.so]"), out)

        write("app/src/main/jniLibs/arm64-v8a/libneeded.so", "not an ELF, never loaded\n")
        val built = runner(":app:assembleDebug").build().output
        assertTrue(built.contains(":app:checkDebugApkNativeLibs"), built)
    }

    @Test
    fun `builds unsigned and says why when signing is external`() {
        project(catalog)
        val out = runner(":app:assembleDebug", "-P$EXTERNAL_SIGNING=sign it with the device's tool").build().output

        assertTrue(out.contains("are unsigned ($EXTERNAL_SIGNING): sign it with the device's tool"), out)
        assertTrue(":app:validateSigningDebug" !in out, out)
        val apk = File(dir, "app/build/outputs/apk/debug").listFiles()!!.single { it.extension == "apk" }
        assertTrue(apk.name.endsWith("-unsigned.apk"), apk.name)
    }

    @Test
    fun `puts the catalog's Compose BOM on every module and refuses a module off it`() {
        project(catalog + "\ncomposeBom = \"$BOM\"\n")
        File(dir, "lib/build.gradle.kts").appendText(
            "\ndependencies { implementation(\"androidx.compose.runtime:runtime\") }\n"
        )
        val built = runner(":lib:assembleDebug").build().output
        assertTrue(built.contains(":lib:checkDebugComposeVersions"), built)

        File(dir, "lib/build.gradle.kts").appendText(
            "\ndependencies { implementation(\"androidx.compose.runtime:runtime\") { version { strictly(\"$OLD\") } } }\n"
        )
        val out = runner(":lib:assembleDebug").buildAndFail().output
        assertTrue(out.contains("Compose off androidx.compose:compose-bom:$BOM (composeBom in the catalog)"), out)
        assertTrue(out.contains("debugCompileClasspath: androidx.compose.runtime:runtime $OLD, the BOM has $PINNED"), out)
    }

    private companion object {
        /** A Compose BOM, the runtime it lists, and an older runtime a module may pin past it. */
        const val BOM = "2026.12.00"
        const val PINNED = "1.13.1"
        const val OLD = "1.13.0"

        /** Class file major version of Java 17 bytecode. */
        const val JAVA_17_CLASS_MAJOR = 61
    }
}
