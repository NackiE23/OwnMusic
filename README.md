# OwnMusic

Personal Android player for local music. No ads, no accounts, no internet permission.

Requirements: [docs/TZ.md](docs/TZ.md) (Ukrainian). Releases: [docs/RELEASE.md](docs/RELEASE.md) (Ukrainian).

Stack: Kotlin, Jetpack Compose, DataStore, Koin. Versions live in [gradle/libs.versions.toml](gradle/libs.versions.toml).

```
./gradlew :app:assembleDebug
./gradlew spotlessCheck :app:testDebugUnitTest :app:lintDebug
```
