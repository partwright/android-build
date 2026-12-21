# android-build

Gradle convention plugins for the lab's Android apps on AGP 9: `ink.partwright.android.build.app`,
`.library` and `.jvm` set SDK levels, the JVM target, JUnit 5 and one Compose BOM from each app's
version catalog.
Published to the Gradle Plugin Portal; its own public repository, ignored by the lab repo, Apache
2.0. Consumers: coderote, iconoclast; anketa and ds-mobile later.

## Commands

- `./check.sh` — ds-mobile's `versions.py`: the lab's Android builds on one Gradle, AGP, Kotlin and
  library set, skipped without a ds-mobile checkout; `validatePlugins` and the TestKit tests, which
  build a fixture app, library and JVM module on the SDK; `--fast` compiles only; 77 without a JDK
  or `ANDROID_HOME`.
- Release: [docs/publishing.md](docs/publishing.md).

## Rules

- **Nothing machine-specific in the repository**: it is public and every app's build reads it. A
  path or JDK comes from the consumer's properties or environment.
- **A behaviour change bumps `version`**: published versions are final.

## Docs

- [docs/design.md](docs/design.md) — what the app owns, why AGP is `compileOnly`, how an app takes a
  release or a local checkout.
- [docs/publishing.md](docs/publishing.md) — the Portal release steps.
