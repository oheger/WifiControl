# AGENTS.md

Android/Kotlin app (Compose, Hilt, Kotest) for controlling local-network services through their Web UIs. Gradle 9.9.4 wrapper; CI runs `./gradlew build` on JDK 21 (`jvmToolChainVersion=21` in `gradle.properties`; Foojay toolchain resolver auto-provisions JDK 21).

## Build & verification
- `./gradlew build` — full CI check. No detekt/ktlint/spotless or standalone typecheck tasks are configured.
- `./gradlew test` — all JVM unit tests; there are no `androidTest` sources, so no device/emulator is needed.
- One module: `./gradlew :domain:testDebugUnitTest` (same task name in `:control`, `:persistence`, `:repository`, `:app`).
- One test class: `./gradlew :app:testDebugUnitTest --tests '*ServiceDetailsUiTest'`.
- Compose `*UiTest` classes only run in debug: `app/build.gradle.kts` excludes `**/*UiTest.class` from `testReleaseUnitTest` because the release manifest lacks test activities. Always use `testDebugUnitTest` for UI tests.
- `settings.gradle.kts` sets `FAIL_ON_PROJECT_REPOS`: declare dependencies via `gradle/libs.versions.toml` and root repositories, never in module build files.

## Module boundaries
- `:domain` — models, `domain.repo.*` interfaces, and use cases. `BaseUseCase.execute()` returns `Flow<Result<O>>` on `UseCaseConfig.dispatcher` (`Dispatchers.IO`, provided by `app.AppModule`).
- `:repository` — implements `domain.repo.*` (`RepositoryModule`, `@Binds`) **and defines the `repository.ds.*` data-source interfaces** that lower layers implement.
- `:control` — Wi-Fi state (`ConnectivityManager`) and UDP multicast discovery; provides data sources via `@Provides` in `control.di.DataSourceModule`. Protocol spec is `docs/Discovery.adoc` (`<code>[:<reply port>]` request, bare URL reply, separate send/listen sockets).
- `:persistence` — DataStore data sources: protobuf-backed `services.pb` for service definitions, preferences `WiFiControlSettings` for the last controlled service. Hilt bindings in `persistence.di.*`.
- `:app` — Compose UI (`MainActivity` → `App()` NavHost, routes in `Navigation.kt`), `@HiltAndroidApp` (`WifiControlApp`), and `AppModule` providing `UseCaseConfig`, app `CoroutineScope`, and `Clock.System`. Depends on all four libraries.

## Toolchain & testing quirks
- `persistence` generates protobuf Java Lite classes from `persistence/src/main/proto/persistent_service_data.proto` (`protocVersion=4.37.1` in `gradle.properties`, `option("lite")`). Generated Java is not committed; keep the `protobufJavaLite` runtime to match.
- Every module enables `useJUnitPlatform()`, `isIncludeAndroidResources = true`, and `isReturnDefaultValues = true`. Unit tests are Kotest (`StringSpec`/`WordSpec`) + MockK; `*UiTest` classes use JUnit4 `AndroidJUnit4` + `createComposeRule()` + Robolectric.
- `*/src/test/resources/kotest.properties` disables Kotest classpath scanning and autoscan: do not rely on auto-discovered `ProjectConfig` or listeners.
- AGP 9 built-in Kotlin is used with KSP for Hilt (`ksp(libs.hilt.compiler)` and `ksp(libs.kotlin.metadata.jvm)` for Kotlin 2.5 metadata compatibility). `app` sets a Java 21 toolchain and enables `coreLibraryDesugaring` (minSdk 24). `-opt-in=kotlin.time.ExperimentalTime` is set in `app`, `domain`, `control`, `repository`; `domain` and `repository` also opt into `ExperimentalCoroutinesApi`.
- New `.kt`/`.kts` files use the Apache 2.0 + SPDX header present throughout the repo. UI string keys are mirrored in `app/src/main/res/values/strings.xml` and `values-de-rDE/strings.xml` — update both.
- Compose UI tests use `performSafeClick()` / `setText()` from `app/src/test/java/com/github/oheger/wificontrol/TestExtensions.kt` (scrolls to the node first; plain `performClick()` can miss off-screen nodes).
