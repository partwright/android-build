# Design

## The app owns the numbers, the plugin owns the wiring

Each app keeps `compileSdk`, `compileSdkMinor`, `minSdk`, `targetSdk` and `jvmTarget` in
`[versions]` of its `libs` catalog; the plugins read them when applied, and a module's own `android
{}` block, evaluated after, overrides any of them. A missing required key fails configuration with
the key's name. `jvmTarget` defaults to 17: the phone builds on its only JDK, 21, and AGP takes
17-21.

## One Compose per app

With `composeBom` in `[versions]`, the app and library plugins add `platform(androidx.compose:compose-bom)`
to every module's `implementation`, so no module names the BOM itself. A BOM only recommends: a
dependency that wants a newer Compose (the design system's floor) wins on the app's runtime
classpath, while a library module that never sees it compiles against the BOM. A method whose
signature changed between the two compiles and then throws `NoSuchMethodError` on the device. So
`check<Variant>ComposeVersions`, ahead of `pre<Variant>Build`, reads the BOM's POM and fails each
variant's compile or runtime classpath that resolves a listed module off the BOM's version. A
strict or enforced platform would silently downgrade that newer dependency instead. Without the key
the plugins leave Compose alone. ds-mobile's `compose.py` still compares the apps with each other.

## AGP and Kotlin come from the app

AGP and the Kotlin Gradle plugin are `compileOnly`: the app's own pin, on the root classpath through
`apply false`, is what runs. The plugins compile against the lowest supported pair in
`gradle/libs.versions.toml`, so they run on that or newer within the major. The tests put the same
pair on the TestKit classpath (`testedPlugins`).

The `jvm` plugin adds `-Xjdk-release` and `options.release` too: a newer JDK's API would compile on
the Mac and fail on the phone. The Android plugins leave that to AGP's boot classpath.

## How an app takes it

A release from the Plugin Portal, pinned in the app's catalog like AGP. A local checkout replaces it
when `ink.partwright.android.build.dir` names one in the machine's `gradle.properties`
(`$GRADLE_USER_HOME`): the app's `settings.gradle.kts` passes it to `pluginManagement {
includeBuild(...) }`, so edits here reach every app without a release. Nothing machine-specific is in
the repository.

The root build names each plugin once, `alias(libs.plugins.<name>) apply false`, with the catalog's
version; modules apply it by bare `id(...)`. A plugin from an included build has no version, so a
module that asks for one fails with "already on the classpath with an unknown version".

## Required native libraries

An app whose jniLibs a script builds, gitignored, lists them in `androidBuild { requiredNativeLibs
}`. A checkout that skipped the script otherwise packages an APK that installs and crashes on the
first `loadLibrary`. The check reads the packaged APK, not the source folder, so a library a
packaging rule drops fails too. Entries carry the ABI: an app may package other ABIs from
dependencies and its own libraries for one.

## External signing

A machine whose keys live elsewhere, such as a phone whose signing app holds them, sets
`ink.partwright.android.build.externalSigning` in its `gradle.properties` to the step that signs.
Every variant then builds unsigned and `assemble` warns with that text. Otherwise AGP makes a debug
keystore of its own, and an APK under it fails as an update of the installed app; an unsigned one
cannot be installed by mistake. A machine property, not a build-script setting, so other machines
build as before.

## Not here

Native toolchains (Go, Rust, musl, MCP wheels) stay in coderote, the one app that builds them.
ktlint and detekt stay per app until a second app wants the same setup.
