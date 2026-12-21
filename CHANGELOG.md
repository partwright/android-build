# Changelog

## 0.4.0
- `composeBom` in the catalog: the app and library plugins put that Compose BOM on every module, and
  `pre<Variant>Build` fails when a compile or runtime classpath resolves a module the BOM lists at
  another version. A library compiled against an older Compose than the app runs crashed only at run
  time.

## 0.3.0
- `androidBuild { requiredNativeLibs }` on the app plugin: `assemble` and `install` fail an APK
  that lacks one of those `<abi>/<file>` libraries, which a skipped native build leaves out of a
  gitignored jniLibs.
- `ink.partwright.android.build.externalSigning` in the machine's `gradle.properties`: the app
  builds unsigned, so AGP makes no debug keystore, and `assemble` warns with the property's text,
  the step that signs instead.

## 0.2.0
- Republished for the Plugin Portal review, `partwright.ink` now verified by DNS.

## 0.1.0
- `ink.partwright.android.build.app`, `.library` and `.jvm`: SDK levels and the JVM target from the
  app's `libs` catalog, JUnit 5 for unit tests, Kotlin and Java output pinned to the JVM target.
