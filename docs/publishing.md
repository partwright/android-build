# Publishing

To the Gradle Plugin Portal as account `partwright`, group `ink.partwright`, verified by a DNS TXT
record on `partwright.ink`. The three plugin IDs passed the Portal's manual review; a new ID goes
through it again, for days. A version is final once published, so bump `version` in
`build.gradle.kts` and the changelog first.

1. `./check.sh`, then `./gradlew publishPlugins --validate-only`.
2. The owner publishes; the key is the fnox profile `android-build`: `secrets exec --why "publish
   android-build <version>" android-build -- ./gradlew publishPlugins`
3. Tag `v<version>` and push it; bump the pin in each app's catalog.

Without the Mac, from a phone: the `publish` workflow
([publish.yml](../.github/workflows/publish.yml)) runs the gate, publishes and pushes the tag;
Actions, `publish`, Run workflow. It refuses a version already tagged. The key is the repository
secrets `GRADLE_PUBLISH_KEY` and `GRADLE_PUBLISH_SECRET`, the same pair as the fnox profile; the
Portal shows it under the account's API Keys. A regenerated pair goes into both places.
