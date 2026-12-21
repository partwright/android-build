# android-build

Gradle convention plugins for Android apps on AGP 9: the Android defaults, the JVM target, lint and
test wiring that every module would otherwise repeat. Each app keeps its own AGP, SDK levels and
library versions in its version catalog; the plugins read them and apply the rest.

On the [Gradle Plugin Portal](https://plugins.gradle.org/search?term=ink.partwright.android.build).

## Use

```toml
# gradle/libs.versions.toml
[versions]
partwright-android-build = "0.4.0"
compileSdk = "37"
minSdk = "28"
targetSdk = "35"
# Optional: one Compose BOM on every module, each classpath checked against it.
composeBom = "2026.12.00"

[plugins]
partwright-android-app = { id = "ink.partwright.android.build.app", version.ref = "partwright-android-build" }
partwright-android-library = { id = "ink.partwright.android.build.library", version.ref = "partwright-android-build" }
partwright-jvm = { id = "ink.partwright.android.build.jvm", version.ref = "partwright-android-build" }
```

The root `build.gradle.kts` names each plugin once with `alias(libs.plugins.<name>) apply false`;
modules apply it by bare `id("ink.partwright.android.build.app")`. Why, and what each plugin sets:
[docs/design.md](docs/design.md).
