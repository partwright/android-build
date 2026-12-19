# Publishing

To the Gradle Plugin Portal as account `partwright`, group `ink.partwright`. The portal reviews a
new plugin ID by hand, for days, and may ask for a DNS TXT record on `partwright.ink`; a version is
final once published, so bump `version` in `build.gradle.kts` and the changelog first.

1. `./check.sh`, then `./gradlew publishPlugins --validate-only`.
2. The owner publishes; the key is the fnox profile `android-build`:
   `secrets exec --why "publish android-build <version>" android-build -- ./gradlew publishPlugins`
3. Tag `v<version>` and push it; bump the pin in each app's catalog.
